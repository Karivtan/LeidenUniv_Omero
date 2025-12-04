package LeidenUniv.Omero;

import org.scijava.plugin.Parameter;
import org.scijava.plugin.Plugin;
import org.scijava.widget.TextWidget;

import fr.igred.omero.repository.DatasetWrapper;
import fr.igred.omero.Client;
import fr.igred.omero.exception.AccessException;
import fr.igred.omero.exception.OMEROServerError;
import fr.igred.omero.exception.ServiceException;
import fr.igred.omero.meta.ExperimenterWrapper;
import ij.IJ;
import ij.ImagePlus;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

import javax.print.DocFlavor.URL;

import org.scijava.command.Command;
import org.scijava.command.ContextCommand;
import org.scijava.log.LogService;

import net.imagej.ImageJ;
import net.imagej.omero.DefaultOMEROService;
import net.imagej.omero.OMEROCredentials;
import net.imagej.omero.OMEROException;
import net.imagej.omero.OMEROServer;
import net.imagej.omero.OMEROSession;
import omero.gateway.Gateway;
import omero.gateway.SecurityContext;
import omero.gateway.exception.DSAccessException;
import omero.gateway.exception.DSOutOfServiceException;

@Plugin(type = Command.class, menuPath = "Plugins>LeidenUniv>OMERO>Upload Test")
public class SmallOmeroTest extends ContextCommand{
	
	@Parameter
	private String server = "omero.services.universiteitleiden.nl";

	@Parameter
	private int port = 4064;

	@Parameter
	private String user;

	@Parameter(style = TextWidget.PASSWORD_STYLE,persist=false)
	private String password;

	private OMEROServer Oserver;
	String host;
	private OMEROCredentials credentials;
	private Gateway mygateway;
	private OMEROSession session;
	private static final Pattern TITLE_AFTER_EXT = Pattern.compile("\\w+\\s?\\[?([^\\[\\]]*)]?");
	private Client client;
	
	// -- OMEROCommand methods --

	public String getServer() {
		return server;
	}

	public int getPort() {
		return port;
	}

	public String getUser() {
		return user;
	}

	private String getPassword() {
		return password;
	}
	
	@Parameter
	private LogService log;

	public static void main(String[] args) {
		// TODO Auto-generated method stub
		final ImageJ ij = new ImageJ();
		ij.ui().showUI();
		Class dw = DatasetWrapper.class;
		IJ.log(""+dw.getResource(dw.getName()));
		
		//ij.command().run(SmallOmeroTest.class, true);
		
	}
	//@Override
	public void run() {// this will be enough to get the username and host and password and port
		ImagePlus imp = IJ.openImage("http://imagej.net/images/blobs.gif");
		IJ.log("loaded");
		IJ.log("converted");
//		IntImagePlus iip = new IntImagePlus(imp);
		//ImagePlusImg ipi = (ImagePlusImg)iip;
	//	Dataset dataset = (Dataset)iip;
		
		// TODO Auto-generated method stub
		try {
			// Connect to OMERO.
	        // Get image collection by user selection
			Oserver = new OMEROServer(getServer(), getPort());
			host=Oserver.host;
			credentials = new OMEROCredentials(getUser(), getPassword());
	        mygateway = connectToOMERO(Oserver,credentials);
	        IJ.log("connected");
	        //long id = session.uploadImage(dataset);
	        List<Long> ids =saveImage(imp);
	        IJ.log("Image uploaded with id: "+ids.get(0));
	        mygateway.close();
	
		}
		catch (final OMEROException | DSOutOfServiceException | ExecutionException | DSAccessException exc) {
			IJ.log(exc.toString());
			StackTraceElement [] sts = exc.getStackTrace();
			for (int i=0;i<sts.length;i++) {
				log.info(sts[i].toString());
			}
			//cancel("Error talking to OMERO: " + exc.getMessage());
		}
		catch (final Exception exc) {
			IJ.log(exc.toString());
			StackTraceElement [] sts = exc.getStackTrace();
			for (int i=0;i<sts.length;i++) {
				log.info(sts[i].toString());
			}
			//cancel("Error talking to OMERO: " + exc.getMessage());
		}
		finally {
			//need to lose the information somehow
		}
	} // so how to get this done without extending the OMEROCommand
	
	/**
	 * @param server Omeroserver
	 * @param credentials Omerocredentials
	 * @return Gateway of the connection
	 * @throws OMEROException when not able to connect
	 */
	public Gateway connectToOMERO(OMEROServer server,OMEROCredentials credentials ) throws OMEROException{
		
		DefaultOMEROService service = new DefaultOMEROService();
		session = service.createSession(server, credentials);
		mygateway = session.getGateway();
		SecurityContext ctx= session.getSecurityContext();
		ExperimenterWrapper user = new ExperimenterWrapper(session.getExperimenter());
		client = new Client(mygateway,ctx,user);
		//client = new Client();
		return mygateway;
	}
	
	
	
	
	/**
	 * Saves an image.
	 *
	 * @param image    The image to save.
	 * @param property The ROI property to group shapes in OMERO.
	 *
	 * @return The OMERO IDs of the (possibly) uploaded image. Should be empty or contain one value.
	 */
	private List<Long> saveImage(ImagePlus image) {
		List<Long> ids = new ArrayList<>(0);
		String title = removeExtension(image.getTitle());
		String path = IJ.getDir("temp")+ title;
		IJ.saveAsTiff(image, path);
		try {
			DatasetWrapper dataset = client.getDataset(1652l);
			ids = dataset.importImage(client, path);
		} catch (AccessException | ServiceException | OMEROServerError | ExecutionException e) {
			IJ.error("Could not import image: " + e.getMessage());
		} catch (NoSuchElementException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (DSOutOfServiceException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (DSAccessException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return ids;
	}
	
	/**
	 * Removes file extension from image title.
	 *
	 * @param title Image title.
	 *
	 * @return The title, without the extension.
	 */
	private static String removeExtension(String title) {
		if (title != null) {
			int index = title.lastIndexOf('.');
			if (index == 0 || index == -1) {
				return title;
			} else {
				String afterExt = TITLE_AFTER_EXT.matcher(title.substring(index + 1)).replaceAll("$1");
				String beforeExt = title.substring(0, index);
				if(beforeExt.toLowerCase().endsWith(".ome") && beforeExt.lastIndexOf('.') > 0) {
					beforeExt = beforeExt.substring(0, beforeExt.lastIndexOf('.'));
				}
				return afterExt.isEmpty() ? beforeExt : beforeExt + "_" + afterExt;
			}
		} else {
			return null;
		}
	}
    
}
