package LeidenUniv.Omero;

import org.scijava.plugin.Parameter;
import org.scijava.widget.TextWidget;
import org.scijava.command.ContextCommand;
import net.imagej.ImageJ;

public class SmallOmeroTest extends ContextCommand{
	
	@Parameter
	private String server = "omero.services.universiteitleiden.nl";

	@Parameter
	private int port = 4064;

	@Parameter
	private String user;

	@Parameter(style = TextWidget.PASSWORD_STYLE,persist=false)
	private String password;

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
	
	
	public static void main(String[] args) {
		// TODO Auto-generated method stub
		final ImageJ ij = new ImageJ();
		ij.ui().showUI();
		ij.command().run(SmallOmeroTest.class, true);
		
	}
	//@Override
	public void run() {// this will be enough to get the username and host and password and port
		// TODO Auto-generated method stub
		
	} // so how to get this done without extending the OMEROCommand
}
