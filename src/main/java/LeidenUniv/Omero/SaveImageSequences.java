package LeidenUniv.Omero;

import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;

import org.scijava.command.Command;
import org.scijava.command.ContextCommand;
import org.scijava.plugin.Parameter;
import org.scijava.plugin.Plugin;
import org.scijava.widget.TextWidget;

import ij.IJ;
import ij.ImagePlus;
import ij.io.DirectoryChooser;
import net.imagej.ImageJ;
import net.imagej.omero.OMEROCredentials;
import net.imagej.omero.OMEROServer;
import net.imagej.patcher.LegacyInjector;
import net.imglib2.type.numeric.RealType;
import omero.gateway.model.ImageData;

@Plugin(type = Command.class, menuPath = "Plugins>LeidenUniv>OMERO>Download Dataset as TIFFs")
public class SaveImageSequences<T extends RealType<T>> extends ContextCommand {
	
	@Parameter
	private String server = "omero.services.universiteitleiden.nl";
	@Parameter
	private int port = 4064;
	@Parameter
	private String user;
	@Parameter(style = TextWidget.PASSWORD_STYLE, persist=false)
	private String password;
	
	private OmeroConnectAndAttach<T> ocad;
	private String dir;
   
	@Override
	public void run() {
		// TODO Auto-generated method stub
		OMEROServer server = new OMEROServer(getServer(), getPort());
		String host=server.host;
		final OMEROCredentials credentials = new OMEROCredentials(getUser(), getPassword());
		credentials.setEncrypted(true);
		
		DirectoryChooser dc = new DirectoryChooser("Please select the folder to save your images");
		dir = dc.getDirectory();
		
		ocad = new OmeroConnectAndAttach<T>();
		
		try {
			Collection<ImageData> images = ocad.getImages(credentials,host,server);
			IJ.log("Downloading OMERO dataset");
	    	downLoadData(images);
		} catch (Exception e) {
			IJ.log("Problem loading the data");
			IJ.log(e.getMessage());
			e.printStackTrace();
		}
    	
	}
	
	/**
	 * @param images the collection to download
	 */
	public void downLoadData (Collection<ImageData> images) {
		if (images!=null){
        	Iterator<ImageData> image = images.iterator();
        	//ImageData data = image.next();
        	 while (image.hasNext()) {
        		 ImageData data = image.next();
        		 String filename = data.getName();
        		 try {
					ImagePlus timp = ocad.openImagePlus(data.getId(), data);
					IJ.saveAs(timp, "Tiff", dir+filename);
					IJ.log("Saving "+data.getName());
				} catch (Exception e) {
					IJ.log("Problem saving "+data.getName());
					IJ.log(e.toString());
                	IJ.log(e.getLocalizedMessage());
                	IJ.log(e.getMessage());
					e.printStackTrace();
				}
    			//IJ.log("Loading "+data.getReference())); // returns null
    			/*IJ.log("fi"+data.getFilesetId());
    			IJ.log("f"+data.getFormat());
    			IJ.log("n"+data.getName());*/
    			// IJ.log("pfp "+data.getParentFilePath()); // returns null
    			// IJ.log("ptf "+data.getPathToFile()); // returns null
        			
        		 /*try {
        			 ImagePlus timp = openImagePlus(data.getId(), data);
        			 timp.show();
	                } catch (Exception e) {
	                	 IJ.log(e.toString());
	                	 IJ.log(e.getLocalizedMessage());
	                	 IJ.log(e.getMessage());
	                	 StackTraceElement[] t = e.getStackTrace();
	                 	for (int i=0;i<t.length;i++){
	                 		IJ.log(t[i].toString());
	                 	}
	                }*/
        	 }
        	 IJ.log("Data is saved in "+dir);
    	}
	}
	
	/**
	 * @return server
	 */
	public String getServer() {
		return server;
	}

	/**
	 * @return portnumber
	 */
	public int getPort() {
		return port;
	}

	/**
	 * @return logged in user
	 */
	public String getUser() {
		return user;
	}

	/**
	 * @return password
	 */
	private String getPassword() {
		return password;
	}

}
