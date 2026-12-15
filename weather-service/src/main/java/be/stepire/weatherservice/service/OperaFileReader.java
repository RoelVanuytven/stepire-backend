package be.stepire.weatherservice.service;

import be.stepire.weatherservice.dto.OperaGrid;
import be.stepire.weatherservice.exception.WeatherSourceException;
import io.jhdf.HdfFile;
import io.jhdf.api.Attribute;
import io.jhdf.api.Dataset;
import io.jhdf.api.Node;
import java.lang.reflect.Array;
import java.nio.file.Path;
import org.springframework.stereotype.Component;

/**
 * Leest de reflectiviteit (dBZ) op één plaats uit een OPERA-radarbeeld. Het bestand is HDF5 in het
 * Europese ODIM-formaat:
 *
 * <ul>
 *   <li>{@code /where}: projectie, grootte van het raster en de linkerbovenhoek;
 *   <li>{@code /dataset1/data1/what}: omrekening van de ruwe waarde naar dBZ ({@code gain}, {@code
 *       offset}) en de waarden voor "geen meting" en "niets gezien";
 *   <li>{@code /dataset1/data1/data}: het raster zelf. We lezen er één pixel uit, niet het hele
 *       beeld.
 * </ul>
 */
@Component
public class OperaFileReader {

  /**
   * De reflectiviteit op een plaats.
   *
   * @param file het radarbestand
   * @param lat breedtegraad
   * @param lon lengtegraad
   * @return dBZ, of {@link Double#NEGATIVE_INFINITY} als de radar daar niets zag
   * @throws WeatherSourceException als het bestand onleesbaar is, de plaats buiten het beeld valt
   *     of er op die plaats geen meting is
   */
  public double dbzAt(Path file, double lat, double lon) {
    try (HdfFile hdf = new HdfFile(file)) {
      OperaGrid grid = readGrid(hdf);
      LaeaProjection projection = LaeaProjection.parse(grid.projdef());
      double[] corner = projection.forward(grid.upperLeftLon(), grid.upperLeftLat());
      double[] point = projection.forward(lon, lat);
      long column = (long) Math.floor((point[0] - corner[0]) / grid.xscale());
      long row = (long) Math.floor((corner[1] - point[1]) / grid.yscale());
      if (column < 0 || row < 0 || column >= grid.xsize() || row >= grid.ysize()) {
        throw new WeatherSourceException("Plaats valt buiten het OPERA-beeld", null);
      }
      Dataset data = hdf.getDatasetByPath("/dataset1/data1/data");
      double raw = firstNumber(data.getData(new long[] {row, column}, new int[] {1, 1}));
      if (raw == grid.undetect()) {
        return Double.NEGATIVE_INFINITY;
      }
      if (raw == grid.nodata()) {
        throw new WeatherSourceException("Geen OPERA-meting op deze plaats", null);
      }
      return grid.offset() + grid.gain() * raw;
    } catch (WeatherSourceException ex) {
      throw ex;
    } catch (RuntimeException ex) {
      throw new WeatherSourceException("OPERA-bestand niet leesbaar", ex);
    }
  }

  private OperaGrid readGrid(HdfFile hdf) {
    Node where = hdf.getByPath("/where");
    Node what = whatNode(hdf);
    return new OperaGrid(
        text(where, "projdef"),
        (int) number(where, "xsize"),
        (int) number(where, "ysize"),
        number(where, "xscale"),
        number(where, "yscale"),
        number(where, "UL_lon"),
        number(where, "UL_lat"),
        number(what, "gain"),
        number(what, "offset"),
        number(what, "nodata"),
        number(what, "undetect"));
  }

  private Node whatNode(HdfFile hdf) {
    for (String path : new String[] {"/dataset1/data1/what", "/dataset1/what"}) {
      try {
        Node node = hdf.getByPath(path);
        if (node.getAttribute("gain") != null) {
          return node;
        }
      } catch (RuntimeException ex) {
        // niet in dit bestand: volgende plaats proberen
      }
    }
    throw new WeatherSourceException("OPERA-bestand zonder omrekening (gain)", null);
  }

  private String text(Node node, String name) {
    Object value = attribute(node, name);
    return value.getClass().isArray() ? String.valueOf(Array.get(value, 0)) : value.toString();
  }

  private double number(Node node, String name) {
    return firstNumber(attribute(node, name));
  }

  private Object attribute(Node node, String name) {
    Attribute attribute = node.getAttribute(name);
    if (attribute == null) {
      throw new WeatherSourceException("OPERA-attribuut ontbreekt: " + name, null);
    }
    return attribute.getData();
  }

  private double firstNumber(Object value) {
    Object current = value;
    while (current != null && current.getClass().isArray()) {
      current = Array.get(current, 0);
    }
    if (current instanceof Number number) {
      return number.doubleValue();
    }
    throw new WeatherSourceException("Geen getal in het OPERA-bestand", null);
  }
}
