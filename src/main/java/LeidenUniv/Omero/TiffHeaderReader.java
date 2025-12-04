package LeidenUniv.Omero;

//import javax.imageio.ImageReader;
import loci.formats.ImageReader;
import loci.formats.meta.IMetadata;
import loci.formats.MetadataTools;
import java.util.Map;

public class TiffHeaderReader {
	
	public static void parseTiff(String st) {
        String path = st;

        // Create metadata store for OME model
        IMetadata metadata = MetadataTools.createOMEXMLMetadata();
        // Create a generic reader (auto-detects TIFF, OME-TIFF, ImageJ TIFF, etc.)
        ImageReader reader = new ImageReader();
        reader.setMetadataStore(metadata);

        // Disable filtering so *all* metadata is kept
        reader.setMetadataFiltered(false);
        reader.setOriginalMetadataPopulated(true);

        // Open the file
        try {
        	reader.setId(path);
        } catch (Exception e) {
        	System.out.print(e.toString());
        }

        // -------------------------------------------------------------
        // 1) CORE METADATA
        // -------------------------------------------------------------
        System.out.println("=== CORE METADATA ===");
        int seriesCount = reader.getSeriesCount();
        System.out.println("Series count = " + seriesCount);

        for (int s = 0; s < seriesCount; s++) {
            reader.setSeries(s);
            System.out.println("\nSeries " + s + ":");
            System.out.println("  SizeX = " + reader.getSizeX());
            System.out.println("  SizeY = " + reader.getSizeY());
            System.out.println("  SizeZ = " + reader.getSizeZ());
            System.out.println("  SizeC = " + reader.getSizeC());
            System.out.println("  SizeT = " + reader.getSizeT());
            System.out.println("  PixelType = " + reader.getPixelType());
            System.out.println("  ImageCount = " + reader.getImageCount());
        }

        // -------------------------------------------------------------
        // 2) ORIGINAL METADATA (raw TIFF tags, ImageJ metadata, etc.)
        // -------------------------------------------------------------
        System.out.println("\n=== ORIGINAL METADATA ===");
        Map<String, Object> global = reader.getGlobalMetadata();
        global.forEach((k, v) -> System.out.println(k + " = " + v));

        // -------------------------------------------------------------
        // 3) GLOBAL METADATA (flattened metadata map)
        // -------------------------------------------------------------
        System.out.println("\n=== GLOBAL METADATA ===");
        for (String key : reader.getGlobalMetadata().keySet()) {
            Object value = reader.getGlobalMetadata().get(key);
            System.out.println(key + ": " + value);
        }

        // -------------------------------------------------------------
        // 4) OME-XML METADATA (if present)
        // -------------------------------------------------------------
        System.out.println("\n=== OME-XML METADATA ===");
        //System.out.println(metadata.dumpXML());

        // Close
        try {
        	reader.close();
        } catch (Exception e) {
        	System.out.println(e.toString());
        }
    }


    public static void main(String[] args) {
        // Replace with your actual TIFF file path
   		parseTiff("C:\\temp\\EvosData\\TestFolder\\TestTif.tif");
    }
}