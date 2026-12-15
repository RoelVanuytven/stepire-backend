"""Maakt opera-test.h5: een klein radarbeeld in hetzelfde ODIM-formaat als EUMETNET OPERA.

Gebruikt door OperaFileReaderUnitTest. Opnieuw maken: pip install h5py numpy && python3 make_opera_test.py

Raster van 10 x 10 pixels van 10 km, linkerbovenhoek = middelpunt van de projectie (51 N, 5 O).
Ruwe waarde -> dBZ = 0,5 x waarde - 32. 0 = niets gezien (undetect), 255 = geen meting (nodata).
"""
import h5py
import numpy as np

raster = np.zeros((10, 10), dtype=np.uint8)
raster[1, 2] = 60   # -2 dBZ: geen regen
raster[2, 3] = 100  # 18 dBZ: regen
raster[3, 3] = 255  # geen meting

with h5py.File("opera-test.h5", "w") as f:
    f.attrs["Conventions"] = np.bytes_("ODIM_H5/V2_4")
    where = f.create_group("where")
    where.attrs["projdef"] = np.bytes_("+proj=laea +lat_0=51 +lon_0=5 +ellps=WGS84")
    where.attrs["xsize"] = np.int64(10)
    where.attrs["ysize"] = np.int64(10)
    where.attrs["xscale"] = np.float64(10000.0)
    where.attrs["yscale"] = np.float64(10000.0)
    where.attrs["UL_lon"] = np.float64(5.0)
    where.attrs["UL_lat"] = np.float64(51.0)
    data1 = f.create_group("dataset1/data1")
    data1.create_dataset("data", data=raster, chunks=(5, 5), compression="gzip")
    what = data1.create_group("what")
    what.attrs["quantity"] = np.bytes_("DBZH")
    what.attrs["gain"] = np.float64(0.5)
    what.attrs["offset"] = np.float64(-32.0)
    what.attrs["nodata"] = np.float64(255.0)
    what.attrs["undetect"] = np.float64(0.0)
