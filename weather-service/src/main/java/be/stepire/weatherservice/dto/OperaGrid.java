package be.stepire.weatherservice.dto;

/**
 * Het raster van een OPERA-radarbeeld (attributen {@code /where} en {@code /dataset1/.../what} uit
 * het ODIM-bestand).
 *
 * @param projdef projectie in PROJ-notatie, bv. {@code +proj=laea +lat_0=55 +lon_0=10 ...}
 * @param xsize aantal kolommen
 * @param ysize aantal rijen
 * @param xscale breedte van een pixel in meter
 * @param yscale hoogte van een pixel in meter
 * @param upperLeftLon lengtegraad van de linkerbovenhoek
 * @param upperLeftLat breedtegraad van de linkerbovenhoek
 * @param gain omrekening: dBZ = offset + gain x waarde
 * @param offset zie gain
 * @param nodata waarde voor "geen meting"
 * @param undetect waarde voor "gemeten, niets gezien"
 */
public record OperaGrid(
    String projdef,
    int xsize,
    int ysize,
    double xscale,
    double yscale,
    double upperLeftLon,
    double upperLeftLat,
    double gain,
    double offset,
    double nodata,
    double undetect) {}
