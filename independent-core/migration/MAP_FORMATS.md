# Реестр карт и высот: реализация отдельно от приёмки

12 ноября 2026. Источник кандидатов эталона — `reference-feature-candidates.json`:
он прямо предупреждает, что строки/changelog не доказывают runtime-поддержку26.1.
Форматы нельзя объявлять полностью перенесёнными на основании расширения имени.

### Форматы из списка владельца

Для карт учитываются геопривязка, ориентация тайлов и наложение. Для объектов применяется отдельный путь импорта с сохранением геометрии и вложений.

| Формат | Поддержка и остаток |
|---|---|
| MBTiles (.mbtiles) | Растровые таблицы `tiles` и `map/images`, схемы XYZ и TMS. Векторные тайлы открыты. |
| RMaps SQLite (.sqlitedb), Big Planet Tracks SQLite | Классическая одноисточниковая схема `tiles(x,y,z,s,image)`, ряд XYZ, уровень `17 − z`. В диалоге SQLite формат выбирается явно. Остальные схемы и реальные файлы требуют сверки. |
| OruxMaps SQLite, Locus sqlitedb, BackCountry Navigator SQLite, Maverick SQLite, OsmAnd SQLite | Открыты отдельные схемы и геопривязка каждого формата. Сходство расширений не доказывает совместимость. |
| DB3 (SQLite3) | Контейнер может содержать уже поддержанную схему MBTiles или классическую RMaps. Произвольные таблицы SQLite остаются открытыми. |
| GeoPackage (.gpkg) | Один растровый набор, EPSG:3857, тайлы 256 × 256, матрица выровнена по глобальной сетке. Открыты другие проекции, размеры тайлов, несколько карт и векторные слои. |
| GeoTIFF (.tif, .tiff) | Поддержанные варианты TIFF6, RGB/gray8, raw/Deflate, EPSG:4326/3857. Остальные варианты описаны в строке GeoTIFF ниже. |
| OziExplorer .map с .ozf2, .ozfx3, JPEG, PNG или BMP | Работают .map с WGS84 и незашифрованным OZF2, JPEG, PNG, BMP и поддержанным GIF. OZFX3 открывается после реализации отдельного декодера. |
| CompeGPS Raster (.rmap), TwoNav (.rmap, .trk) | RMAP как растр и TwoNav TRK как объект открыты. |
| Memory-Map QuickChart (.qct) | Открыты разновидности контейнера и геопривязка. |
| KMZ (Google Earth / Garmin Custom Map), KML, GPX | KML, KMZ и GPX уже импортируются как объекты. Растровые `GroundOverlay` внутри KML/KMZ и Garmin Custom Maps остаются открытыми. |
| ZIP-архив тайлов XYZ, ZIP-архив тайлов TMS | Растровые PNG/JPEG/WebP 256 × 256 по пути `z/x/y`. Порядок строк выбирается в диалоге. |
| AlpineQuest Portable Georeferenced Data (.pgd) | Читатель PGD v1 загружает один растровый канал и его уровни масштаба через каталог карт. Подтверждённые описания координат `SHFT`, `PPRO` (EPSG:3857 и 3395), `AFIN`, `PROJ` и `PROP` преобразуются к сетке Web Mercator. Для выровненных тайлов изображение переносится напрямую, для калиброванного растра преобразуются пиксели. Открыты несколько каналов, другие проекции, геометрия обрезки покрытия и сверка реального экспорта v26.1. |
| AlpineQuest (.aqm), Garmin (.img, .jnx), Magellan (.rmp), AT5 (Lowrance), SML | Читатели открыты. Для SML нужно определить программу и разновидность формата. |
| SRTM (.hgt) | Один локальный SRTM HGT на проект. Управление высотой центра и построение шести карт DEM помещены в отдельную ветку каталога. Автозагрузка и несколько плиток остаются открытыми. |
| WMS/TMS (онлайн-источники) | Предустановленные источники с ограничивающим прямоугольником работают через каталог. Пользовательские WMS и TMS остаются открытыми. |
| ECW, JPEG2000 (.jp2) | Читатели растра и геопривязки открыты. |
| JPEG (.jpg), PNG, BMP | Читаются как калиброванные изображения с Ozi .map. Для самостоятельных карт остаётся поддержать world file или другие известные источники геопривязки. |

На `debb729` сценарий `pgdmap` прошёл по 52 проверки на API 23 и 35. Два синтетических файла подтвердили наложение растрового PGD на кэшированную онлайн-карту, адресацию двух масштабов, аффинное преобразование, сохранность исходника и отказ при неверной сигнатуре. Пользовательские файлы и парная сверка с v26.1 остаются открытыми. [CI №455](https://github.com/trol1999god-ship-it/WarriorRus1.2/actions/runs/50408621924)

На `eb4a223` путь «Карты → Доступные карты → Память устройства» использует системный выбор файла и отдельную приватную копию для каждого слоя. По CI #399 прошли MBTiles поверх предустановленной онлайн-карты, GeoTIFF, пара .map с PNG, ошибка импорта, повторное открытие и показ одного слоя с переходом к границам. Выбор Ozi использует те же декодеры JPEG, BMP, GIF и OZF2, что и прежний импорт. [CI #399](https://github.com/trol1999god-ship-it/WarriorRus1.2/actions/runs/48909871339)

На `1480785` сценарий `tilearchives` прошёл по 55 проверок на API 23 и 35. Четыре синтетических файла подтвердили адресацию XYZ, TMS, GeoPackage и RMaps и сохранение прежних слоёв и KML. Проверен отказ для ZIP с небезопасным путём. Для новых форматов следующий шаг — импорт реальных файлов с известными границами и контрольными координатами. [CI #400](https://github.com/trol1999god-ship-it/WarriorRus1.2/actions/runs/48992533201)

| Семейство | Сейчас в independent-core | Следующий результат / критерий | Приёмка |
|---|---|---|---|
| Raster MBTiles, TMS/XYZ | `OfflineTiles`, приватный импорт, стандартный `tiles` и нормализованные `map/images`; PNG/JPEG/WebP через ограниченный Android decode. `offlineformats` проверяет валидные/отклоняемые контрольные SQLite. | Сохранить read-only вход, CRS EPSG:3857 и схемы строк; перечень контрольных файлов/zoom/границ, отсутствие замены прежнего файла при ошибке. | Сторонние файлы/программы и географическая сверка открыты. |
| Кеш источников и MBTiles-снимок | `OnlineTiles`, `CacheExport`; online cache EPSG:3857/3395; экспорт в3857/TMS. Composition-aware export code3f72957/c230680, CI42074949288 SUCCESS46both/cacheexport69/8originalPNG reviewed; jobs ee7/CI43001233957 SUCCESS46both/actualforce-stop→explicit missing-only resume. | Явный экспорт фактического состава/alpha/order/visibility без сети и объектов; сохранить явные pause/resume jobs, затем проверить реальные провайдеры/объёмы/ошибки хранения. | Реальные политики провайдеров, объёмы/прерывания и совместимость открыты. |
| GeoTIFF, включая NoData | Bounded TIFF6→existing MBTiles/catalog/renderer: raw/Deflate8/32946/predictor1/2, RGB/gray8/alpha/NoData; strips/tiles. EPSG4326/3857/AreaPoint. Tiled3c875+1254/CI43114388829 SUCCESS46both/native200/64PNG reviewed. Affine34264 code90020f3/CI43134277461: native391both, API23full46success/API35full44failure(adb offline delivery/before managerrotation),44PNG/allmember SHAverified. GEOTIFF_IMPORT/DEFLATE/TILED/AFFINE.md. | Следующие подтверждённые layouts/CRS/overview/palette/DEM только с bounded контрактом; сохранить отказ неподдержанного, extent/native pixels/Cancel/data. | Synthetic control georeference проверена scoped; все реальные форматы/файлы26.1 и проекции не приняты. |
| CompeGPS RMAP | Кандидат из changelog; reader отсутствует. | Проверяемая спецификация/контрольный файл и bounded metadata/tile reader, интеграция каталога/состава без переписывания оригинала. | Runtime эталона/форматная совместимость открыты. |
| OziExplorer `.map` + JPEG/PNG/BMP/GIF | PNG/JPEG explicit pair/Version2.2/UTF8/WGS84 affine/shared importer/region LRU: fbc64ea/CI43139985094 native581both/API23full46success/API35full41failure(adb offline);4newOziPNG viewed/all548+538member SHAverified; migration/OZI_IMPORT.md. Raw BMP24/32 code8d26807/CI43146921585 SUCCESS46both/native748/16scopedPNG/all550+554memberSHAverified; JVM754/source78/SDK23, scoped verified OZI_BMP.md. Static GIF87/89 singlefullframe localcandidate/GIF323/source79/SDK23, native pending (OZI_GIF.md); animation/другие CRS/codepages/neatline отсутствуют. | Парсер calibration/projection, безопасное разрешение соседнего изображения через явный import, контроль координат/поворота/границ. | Датумы/калибровка и реальные файлы эталона открыты. |
| DEM/height rasters | Signed16 HGT1201²/3601², private owner/CAS install/remove, manual centre, coverage и read-only профиль raw геометрии. HGT_DEM.md/DEM_PROFILE.md. После test-helper root-task fix7230 и scoped graph ancestor:1254/CI43114388829 SUCCESS46both; code90020/CI43134277461 профиль/data PASS обеAPI, весь run failure44на35. | Следующие реально подтверждённые height форматы/геопривязка/no-data/interpolation, hillshade/визуализация/collection; без GPS, координаты/высоты объектов не менять автоматически. | Вертикальный datum исходного SRTM без преобразования; форматный реестр эталона/участки/погрешности/совместимость открыты. |

Общие зависимости: CRS/extent/zoom и отсутствие данных должны быть явными;
недостоверную геопривязку следует отклонять, а не угадывать. Файлы оригинала,
действующий состав, KML/assets и кеш сохраняются при неудаче. Readers используют
ограниченные размеры/количество элементов; импортированный SQLite не исполняет
произвольные views/virtual tables. Набор форматов и пользовательские действия
расширяются вертикально, с renderer/catalog integration, а не только тестами.

Affine34264 — локальный следующий кандидат существующего importer: GEOTIFF_AFFINE.md,
JVM33/81986/Geo432/SDK23/source73; Androidruntime pending, НЕ1254CI.

Affine code90020f3/CI43134277461: offlineformats391 PASS обеAPI; API23full46
SUCCESS, API35full44/46 FAILURE (adb offline: managervisual screenshot pull /
managerrotation доinstrumentation). Это НЕполный green CI. Все44 относящихся
PNG просмотрены, source/outer/inner/allmembers546/534SHA verified; scoped bounds/
native pixels/Cancel/refusals/data PASS. GEOTIFF_AFFINE.md. Следующая проверка
изменённого Ozi включает все46 и исходные GeoTIFF guards, не blindrerun90020.
