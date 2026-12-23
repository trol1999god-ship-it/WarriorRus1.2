"""Run actual JVM checks of projection, hit testing, compass and tile planning."""
from pathlib import Path
import subprocess,tempfile,json,sys
root=Path(__file__).resolve().parent
modules=['MapDisplayResolution','SvgPath','SvgIcon','KmlSymbolAssets','MapCompositionPresets','KmlComponentStyleEdit','KmlComponentStyle','HgtHillshade','GifRaster','BmpRaster','OziCalibration','DemProfile','TrackStatistics','KmlTrackStatistics','TrackDisplayFilter','HgtRaster','GeoRasterTransform','GeoTiffRaster','CompositionDownloadJob','RasterExportFile','MapComposition','GeometryCloseDraft','GeometryPartChoiceDraft','GeometryMapUndoDraft','GeometryConfirmationDraft','VertexEditDraft','ObjectConfirmationDraft','ObjectMoveDraft','ObjectFormDraft','ObjectSelectionState','ObjectEditorDraft','KmlXml','ObjectDescription','KmlTimeFilter','ObjectVisibility','ObjectListing','ObjectClipboard','ObjectTree','GeometryMapState','GeometryVertices','GeometryCoordinates','GeometryEdits','GeometryDraft','Coordinates','PolarGrid','TransverseMercator','CrsTransform','CoordinateCatalog','MapMath','MapHitTest','CompassMath','TileRegion','TileProjection','TileSource','MapCatalog','TileDownloadPlan']
tests=['MapDisplayResolutionTests','SvgPathTests','SvgIconTests','KmlSymbolAssetsTests','MapCompositionPresetsTests','KmlComponentStyleEditTests','KmlComponentStyleTests','HgtHillshadeTests','GifTests','BmpTests','OziTests','DemProfileTests','TrackStatisticsTests','TrackDisplayFilterTests','HgtTests','GeoTiffTests','CompositionDownloadJobTests','RasterExportFileTests','MapCompositionTests','GeometryCloseDraftTests','GeometryPartChoiceDraftTests','GeometryMapUndoDraftTests','GeometryConfirmationDraftTests','VertexEditDraftTests','ObjectConfirmationDraftTests','ObjectMoveDraftTests','ObjectFormDraftTests','ObjectSelectionStateTests','ObjectEditorDraftTests','KmlXmlTests','ObjectDescriptionTests','KmlTimeFilterTests','ObjectVisibilityTests','ObjectListingTests','ObjectClipboardTests','ObjectTreeTests','GeometryMapStateTests','GeometryVerticesTests','GeometryCoordinatesTests','GeometryEditsTests','CoordinateTests','CoordinateCatalogTests','MapMathTests','MapHitTestTests','CompassMathTests','TileRegionTests']
with tempfile.TemporaryDirectory(prefix='rk-jvm-') as temp:
 w=Path(temp);compiler=w/'Compile.java';compiler.write_text('class Compile {public static void main(String[] args){int code=javax.tools.ToolProvider.getSystemJavaCompiler().run(null,System.out,System.err,args);if(code!=0)System.exit(code);}}')
 modules.extend(['PgdArchive','PgdProjection'])
 tests.extend(['UiTextTests','PgdArchiveTests'])
 sources=[root/'src/org/rabochaya/projects'/f'{m}.java' for m in modules]+[root/'tests'/f'{m}.java' for m in tests]+[root/'tests/UiText.java',root/'tests/GeoTiffFixtures.java',root/'tests/OziFixtures.java',root/'tests/BmpFixtures.java',root/'tests/GifFixtures.java',root/'tests/PgdFixture.java']
 subprocess.run(['java',str(compiler),'-d',str(w),*map(str,sources)],check=True)
 results=[]
 for test in tests:
  name='org.rabochaya.projects.'+test if test in ('TileRegionTests','TrackStatisticsTests','TrackDisplayFilterTests','CoordinateCatalogTests','PgdArchiveTests') else test
  args=[]
  if test=='GifTests':args=[root/'tests/fixtures/gif']
  if test=='KmlComponentStyleEditTests':args=[root/'tests/fixtures/kml22-schema']
  if test=='CoordinateCatalogTests':args=[root.parent/'independent-app/assets/coordinates/epsg.tsv',root/'tests/epsg-proj-controls.tsv.gz']
  result=subprocess.run(['java','-cp',str(w),name,*map(str,args)],text=True,capture_output=True)
  if result.returncode:
   print(result.stdout,end='');print(result.stderr,end='',file=sys.stderr);raise SystemExit(result.returncode)
  print(result.stdout.strip());results.append({'test':test,'result':result.stdout.strip()})
 (root.parent/'security/jvm-current.json').write_text(json.dumps(results,indent=2)+'\n')
