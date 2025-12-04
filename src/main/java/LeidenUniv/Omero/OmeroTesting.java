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

@Plugin(type = Command.class, menuPath = "Plugins>LeidenUniv>OMERO>OmeroTests")
public class OmeroTesting <T extends RealType<T>> extends ContextCommand{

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
			IJ.log("Testing OMERO");
		} catch (Exception e) {
			IJ.log("Problem loading the data");
			IJ.log(e.getMessage());
			e.printStackTrace();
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
