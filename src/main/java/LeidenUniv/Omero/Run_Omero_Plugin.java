package LeidenUniv.Omero;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Vector;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

import org.scijava.command.Command;
import org.scijava.command.ContextCommand;
import org.scijava.plugin.Parameter;
import org.scijava.plugin.Plugin;
import org.scijava.widget.TextWidget;

import java.awt.MenuBar;
import java.awt.AWTEvent;

import java.awt.Choice;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Menu;
import java.awt.MenuItem;
import java.awt.Scrollbar;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Point2D.Double;
import java.beans.PropertyChangeEvent;
import java.security.CodeSource;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import LeidenUniv.Fish.NeighbourhoodLocalizationAnalysis;
import LeidenUniv.Fish.Pixel_counter;
import LeidenUniv.Tools.MultiSurf;
import LeidenUniv.Tools.PI_Hoechst_Measurements;
import ij.ImagePlus;
import ij.WindowManager;
import ij.IJ;
import ij.ImageJ;
import ij.measure.ResultsTable;
import ij.plugin.Duplicator;
import ij.plugin.frame.RoiManager;
import net.imagej.omero.OMEROCredentials;
import net.imagej.omero.OMEROServer;
import net.imglib2.type.numeric.RealType;
import omero.gateway.facility.ROIFacility;
import omero.gateway.model.EllipseData;
import omero.gateway.model.ImageData;
import omero.gateway.model.PolygonData;
import omero.gateway.model.ROIData;
import omero.gateway.model.ROIResult;
import omero.gateway.model.RectangleData;
import omero.gateway.model.ShapeData;
import omero.log.LogMessage;
import ij.gui.DialogListener;
import ij.gui.GenericDialog;
import ij.gui.Roi;
import ij.io.DirectoryChooser;

import org.openmicroscopy.shoola.MainIJPlugin;
import org.openmicroscopy.shoola.env.Container;
import org.openmicroscopy.shoola.env.LookupNames;
import org.openmicroscopy.shoola.env.data.DataServicesFactory;
import org.openmicroscopy.shoola.env.init.StartupException;
import org.openmicroscopy.shoola.util.ui.MacOSMenuHandler;
import org.openmicroscopy.shoola.util.ui.UIUtilities;

/*
 * #Todo some plugins added
 */

@Plugin(type = Command.class, menuPath = "Plugins>LeidenUniv>OMERO>Run OMERO Plugin")
public class Run_Omero_Plugin<T extends RealType<T>> extends ContextCommand implements DialogListener {
	private String[][] plugins;
	private int prevFchoice=0,Fchoice=0;
	@Parameter
	private String server = "localhost";
	@Parameter
	private int port = 4064;
	@Parameter
	private String user;
	@Parameter(style = TextWidget.PASSWORD_STYLE, persist=false)
	private String password;
	private OMEROServer os;
	private OMEROCredentials credentials;
	private Container container;
	private String configFile;
	private static final Pattern TITLE_AFTER_EXT = Pattern.compile("\\w+\\s?\\[?([^\\[\\]]*)]?");
    /**
     * sets the location and size of the logwindow to 1/4th of the width, and 1/2 of the height of the screen, left top
     */
    public void setLogWindowSizeAndLocation() {
    	Window logwindow =WindowManager.getWindow("Log");
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		int width = (int)screenSize.getWidth();
		int height = (int)screenSize.getHeight();
        logwindow.setSize(width/4, height/2);
        logwindow.setLocation(0, 0);
        logwindow.toFront();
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
	 * @return user that is logged in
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

	/**
	 * Reacts to a change in the selection folder to show the subplugins
	 */
    @Override
	public boolean dialogItemChanged(GenericDialog dlog, AWTEvent arg1) {
		Component [] cps =dlog.getComponents();
       	Fchoice = ((Choice)cps[1]).getSelectedIndex();
       	//Pchoice = ((Choice)cps[3]).getSelectedIndex();
       	if (Fchoice!=prevFchoice) {
	        ((Choice)cps[3]).removeAll();
	        for (int i=0;i<plugins[Fchoice].length;i++) {
	        	((Choice)cps[3]).add(plugins[Fchoice][i]);
	        }
       	}
       	prevFchoice=Fchoice;
		return true;
	}
	@Override
	public void run() {
		setLogindata();
		String cmnd=getCmnd();
        //plugin was chosen, now we run the corresponding code
        if (cmnd.equalsIgnoreCase("Open Omero Dataset")) {
        	IJ.showMessage("This plugin is not suitable for use in this manner\nThis can only be used to download a dataset into FIJI");
        } else if (cmnd.equalsIgnoreCase("Run Omero Plugin")) {
        	IJ.showMessage("Circular referencing not allowed");
        } else if (cmnd.equalsIgnoreCase("PixelCount")){
        	pixelcount();
        	IJ.log("Pixelcount done");
        }   else if (cmnd.equalsIgnoreCase("Neighbourhood localization analysis")){
        	IJ.log("Running omero plugin");
        	OmeroConnectAndAttach<T> ocad = new OmeroConnectAndAttach<T>(); 
        	Collection<ImageData> images=null;
			try {
				images = ocad.getImages(credentials, server, os);
			} catch (Exception e) {
				IJ.log("Error loading images");
				e.printStackTrace();
			}
        	
        	if (images!=null){
            	Iterator<ImageData> image = images.iterator(); 
            	int counter=0; 
            	String [] thm = {"Bernsen","Phansalkar","Contrast","Mean","Median","MidGrey","Niblack","Otsu","Sauvola" };
        		GenericDialog gd = new GenericDialog("Options");
        		gd.addMessage("The plugin will crash when selecting channels that are not in you images");
        		gd.addSlider("Select the channel that contains the main features",1.0, 6.0,1.0); // last value = default channel
        		gd.addSlider("Select the channel which you want to check for co-localization",1.0, 6.0,2.0); // last value = default channel
        		gd.addNumericField("Minimum object size: ", 100.0, 0,5," in pixels");
        		gd.addNumericField("Neighbourhood size: ", 5.0,0,5," in pixels");
        		gd.addChoice("Main local threshold method: ",thm,thm[0]);
        		gd.showDialog();
        		if (gd.wasCanceled()) return;
        		int fC=(int)gd.getNextNumber()-1;
        		int dC=(int)gd.getNextNumber()-1;
        		int MinObjSize=(int)gd.getNextNumber();
        		int RimSize=(int)gd.getNextNumber();
        		int thmi = gd.getNextChoiceIndex();
        		ResultsTable settings = new ResultsTable();
        		settings.addValue("Threshold method", thm[thmi]);
        		settings.addValue("Main channel", fC);
        		settings.addValue("Secondary channel", dC);
        		settings.addValue("Minimum object size", MinObjSize);
        		settings.addValue("Neighbourhood size", RimSize);
	            while (image.hasNext()) {
	            	counter++;
	                ImageData data = image.next();
	                //need to get the log window and position it
	                setLogWindowSizeAndLocation();
	                IJ.log("Loading image "+counter+" of "+images.size());
	                // here we load all single images, can be too much data
	                try {
	                	ImagePlus timp = ocad.openImagePlus(data.getId(), data);
	                	NeighbourhoodLocalizationAnalysis nla = new NeighbourhoodLocalizationAnalysis();
	                	ResultsTable [] rts = nla.getNeighbourhoodLocalizationAnalysis(timp, fC, dC, MinObjSize, RimSize, thmi);
		                ocad.attachDataToImage(rts[1], 2,data, "details");
		                ocad.attachDataToImage(rts[0], 1,data, "totals");
		                ocad.attachDataToImage(settings, 1,data, "settings");
		                ocad.attachRoisToImage(nla.getNeighbourhoodRois(), data, "rois");
	                } catch (Exception e) {
	                	 IJ.log("Error Loading image "+counter+" of "+images.size());
	                	 IJ.log(e.toString());
	                	 IJ.log(e.getLocalizedMessage());
	                	 IJ.log(e.getMessage());
                    	StackTraceElement[] t = e.getStackTrace();
                    	for (int i=0;i<t.length;i++){
                    		IJ.log(t[i].toString());
                    	}
	                }
	            }
            }
        	IJ.log("Done running omero plugin");
        } else if (cmnd.equalsIgnoreCase("PI Hoechst Quantification")) {
        	IJ.log("Running quantification");
        	OmeroConnectAndAttach<T> om = new OmeroConnectAndAttach<T>(); 
        	Collection<ImageData> images=null;
			try {
				images = om.getImages(credentials, server, os);
			} catch (Exception e) {
				IJ.log("Error loading images");
				e.printStackTrace();
			}
        	if (images!=null){
        		int counter=0; 
            	Iterator<ImageData> image = images.iterator(); 
            	ResultsTable dataSet = new ResultsTable();
            	//add menu
            	GenericDialog gd = new GenericDialog("Settings");
            	gd.addNumericField("Region size", 5.0, 0);
            	gd.addNumericField("Prominence for maxima finding", 10.0, 0);
            	gd.addNumericField("Channel number of Hoechst channel", 1, 0);
            	gd.addNumericField("Channel number of PI channel", 2, 0);
            	gd.addNumericField("Cut off 1st channel", 45, 0);
            	gd.addNumericField("Cut off last channel", 33, 0);
            	gd.showDialog();
            	
            	int rsize = (int)gd.getNextNumber();
            	int prom = (int)gd.getNextNumber();
            	int hch= (int)gd.getNextNumber();
            	int pch= (int)gd.getNextNumber();
            	int hLimit = (int)gd.getNextNumber();
            	int pLimit = (int)gd.getNextNumber();
            	
            	while (image.hasNext()) {
            	//if (image.hasNext()) {
            		counter++;
            		ImageData data = image.next();
            		setLogWindowSizeAndLocation();
            		try {
	                	ImagePlus timp = om.openImagePlus(data.getId(), data);
	                	ResultsTable [] rts = PI_Hoechst_Measurements.getOmeroData(timp,hch,pch,rsize,prom,pLimit,hLimit);
		                om.attachDataToImage(rts[0], 0,data, "details");
		                dataSet.incrementCounter();
		                dataSet.addValue("Image Name",rts[1].getStringValue("Image Name",0));
		                dataSet.addValue("% Cell Death",rts[1].getValue("% Cell Death", 0));
	                } catch (Exception e) {
	                	 IJ.log("Error Loading image "+counter+" of "+images.size());
	                	 IJ.log(e.toString());
	                	 IJ.log(e.getLocalizedMessage());
	                	 IJ.log(e.getMessage());
                    	StackTraceElement[] t = e.getStackTrace();
                    	for (int i=0;i<t.length;i++){
                    		IJ.log(t[i].toString());
                    	}
	                }
            		
            	}
            	try {
            		om.attachDataToDataset(dataSet, 1, "Dataset Summary");// to implement
            		
            	} catch (Exception e) {
               	 IJ.log("Could not attach table to dataset");
               	 IJ.log(e.toString());
               	 IJ.log(e.getLocalizedMessage());
               	 IJ.log(e.getMessage());
               	StackTraceElement[] t = e.getStackTrace();
               	for (int i=0;i<t.length;i++){
               		IJ.log(t[i].toString());
               	}
               }
        	}
        	IJ.log("Finished quantification");
        } /*else if (cmnd.equalsIgnoreCase("Timed Skeleton Analysis")) {
        	// here we need to attach tables but also images as well as other filetypes
        	//We need to pass to getOmeroDatasetandattach for tiff images, a file, description, type, mime type (for example "image/tiff"), and the imagedata
        	IJ.log("Running quantification");
        	getOmeroDatasetAndAttachData om = new getOmeroDatasetAndAttachData();
        	Collection<ImageData> images = om.getImageCollection(); // this gives the version error
        	if (images!=null){
        		int counter=0; 
            	Iterator<ImageData> image = images.iterator(); 
            	while (image.hasNext()) {
            	//if (image.hasNext()) {
            		counter++;
            		ImageData data = image.next();
            		setLogWindowSizeAndLocation();
            		try {
	                	ImagePlus timp = om.openImagePlus(data.getId(), data, data.getGroupId());
	                	ResultsTable [] rts = PI_Hoechst_Measurements.getOmeroData(timp,hch,pch,rsize,prom,pLimit,hLimit);
		                om.attachDataToImage(rts[0], 0,data, "details");
		                dataSet.incrementCounter();
		                dataSet.addValue("Image Name",rts[1].getStringValue("Image Name",0));
		                dataSet.addValue("% Cell Death",rts[1].getValue("% Cell Death", 0));
	                } catch (Exception e) {
	                	 IJ.log("Error Loading image "+counter+" of "+images.size());
	                	 IJ.log(e.toString());
	                	 IJ.log(e.getLocalizedMessage());
	                	 IJ.log(e.getMessage());
                    	StackTraceElement[] t = e.getStackTrace();
                    	for (int i=0;i<t.length;i++){
                    		IJ.log(t[i].toString());
                    	}
	                }
            		
            	}
            	try {
            		om.attachDataToDataset(dataSet, 1, "Dataset Summary");// to implement
            		
            	} catch (Exception e) {
               	 IJ.log("Could not attach table to dataset");
               	 IJ.log(e.toString());
               	 IJ.log(e.getLocalizedMessage());
               	 IJ.log(e.getMessage());
               	StackTraceElement[] t = e.getStackTrace();
               	for (int i=0;i<t.length;i++){
               		IJ.log(t[i].toString());
               	}
               }
        	}
        	IJ.log("Finished quantification");
        }*/
        else if (cmnd.equalsIgnoreCase("Multi SRRF")) {
        	MultiSRRF();
        } else {
        	IJ.log(cmnd);
			IJ.showMessage("not implemented yet");
			
		}
	}
	
	public ArrayList<Long> MultiSRRF(){
		IJ.log("Calculating SRRF images");
		ArrayList<Long> lst= new ArrayList<Long>() ;
    	OmeroConnectAndAttach<T> om = new OmeroConnectAndAttach<T>(); 
    	Collection<ImageData> images=null;
    	DirectoryChooser dc = new DirectoryChooser("Choose the folder to temporarily save your srrfed images");
    	String dir = dc.getDirectory();
    	
    	GenericDialog gd = new GenericDialog("SRRF settings");
		gd.addSlider("Ring radius (smaller = better resolution)", 0.1, 3.0, 0.5);
		gd.addSlider("Radiality Magnification (bigger = better resolution)",1,10,5);
		gd.addSlider("Axes in ring (bigger = better resolution)",2,8,6);
		gd.addCheckbox("Apply Gaussian blur of 1 after SRRF", true);
		
		gd.showDialog();
		if (gd.wasCanceled()) {
			return null;
		}
		@SuppressWarnings("unchecked")
		Vector<Scrollbar> v = gd.getSliders();
		Scrollbar b1 = (Scrollbar) v.get(0);
		Scrollbar b2 = (Scrollbar) v.get(1);
		Scrollbar b3 = (Scrollbar) v.get(2);
		double v1 =b1.getValue(); //returns from 5 to ? 150
		double v2 =b2.getValue(); //returns from 1 to ? 10
		double v3 =b3.getValue(); //returns from 2 to ? 8
		boolean blur =gd.getNextBoolean();
		
		try {
			images = om.getImages(credentials, server, os);
		} catch (Exception e) {
			IJ.log("Error loading images");
			e.printStackTrace();
		}
    	if (images!=null){
    		Iterator<ImageData> image = images.iterator(); 
    		while (image.hasNext()) {
        		ImageData data = image.next();
        		setLogWindowSizeAndLocation();
        		try {
                	ImagePlus timp = om.openImagePlus(data.getId(), data);
                	String tit=timp.getTitle();
                	tit = removeExtension(tit);
                	
                	
        			
                	// here we want to check for ROIs if possible
                	ROIFacility rf = om.getGateway().getFacility(ROIFacility.class);
                	
                	List<ROIResult> roiresults = rf.loadROIs(om.getCTX(), data.getId());
                	// could either be a list of roiresults, or a single roiresult in a list
                	// it is a single 1, always, even if no rois are present
                	// loading the first one
                	Collection<ROIData> rd = roiresults.get(0).getROIs();
                	//could either be a list of ROIData, or a single roiDatain a Collection
                	IJ.log("analyzing Image ROIs. Rois to analyze: "+rd.size());
                	if (rd.size()>0) {
                		Object [] crd = rd.toArray(); // gets the first ROIData object
	                	// this number increases with more ROIs.
                		for (int i=0;i<crd.length;i++) {
                			List<ShapeData> cshapes = ((ROIData)crd[i]).getShapes();
                			//	could either be a list of ShapeData, or a single ShapeData in a List
                			ShapeData cs=cshapes.get(0); // get the first shape
                			Roi newRoi=new Roi(0,0,timp.getWidth(),timp.getHeight());
                			if (cs instanceof RectangleData) {
                				RectangleData rect = (RectangleData)cs;
                				newRoi = new Roi(rect.getX(),rect.getY(),rect.getWidth(),rect.getHeight());
                				
                			} else if (cs instanceof EllipseData){
                				// here we can convert round and polygondata
                				EllipseData ed = (EllipseData)cs;
                				newRoi = new Roi(ed.getX()-ed.getRadiusX(),ed.getY()-ed.getRadiusY(),ed.getX()+ed.getRadiusX(),ed.getY()+ed.getRadiusY());
                			} else if ( cs instanceof PolygonData) {
                				PolygonData pd = (PolygonData)cs;
                				List<Point2D.Double> p2d = pd.getPoints();
                				double maxx=0, maxy=0;
                				double minx=java.lang.Double.MAX_VALUE, miny=java.lang.Double.MAX_VALUE;
                				for (int j=0;j<p2d.size();j++) {
                					Point2D.Double cp2d=p2d.get(i);
                					if (minx>cp2d.x) {
                						minx=cp2d.x;
                					}
                					if (miny>cp2d.y) {
                						miny=cp2d.y;
                					}
                					if (maxx<cp2d.x) {
                						maxx=cp2d.x;
                					}
                					if (maxy<cp2d.y) {
                						maxy=cp2d.y;
                					}
                				}
                				newRoi = new Roi(minx,miny,maxx,maxy);
                			} else {
                				IJ.log("Cannot analyse this type of Roi: "+cs.getClass().toString());
                				continue;
                			}
                			timp.setRoi(newRoi);
            				// here we do the SRRF on ROIs
            				Duplicator di = new Duplicator();
            				ImagePlus ttimp =di.run(timp, 1, 1, 1, timp.getNSlices(), 1, timp.getNFrames());
            				
            				IJ.log("Calculating SRRF image for " +timp.getTitle()+" Roi #"+i);
            				ttimp.show();
            				MultiSurf ms = new MultiSurf();
    	                	ImagePlus srrfed = ms.SRRFImage(ttimp, v1/50,(int)v2, (int)v3);
    	                	if (blur) {
    	                		IJ.run(srrfed, "Gaussian Blur...", "sigma=1");
    	                	}
    	                	String path = dir+"SRRFED"+tit+"Roi#"+i+".tiff";
    	                	IJ.saveAs(srrfed, "Tiff", path);
    	                	srrfed.hide();
    	                	srrfed.close();
    	                	// Now we need to upload the image
    	                	IJ.log(""+om.getDatasetID());
    	                	om.uploadImageToDataset(srrfed, path, om.getDatasetID()); // we really need to get the dataset of the image.
                		}
                	} else {
                	// and back to the rest if there are no ROIs
                	
	                	IJ.log("Calculating SRRF image for " +timp.getTitle());
	                	timp.show();
	                	MultiSurf ms = new MultiSurf();
	                	ImagePlus srrfed = ms.SRRFImage(timp, v1/50,(int)v2, (int)v3);
	                	if (blur) {
	                		IJ.run(srrfed, "Gaussian Blur...", "sigma=1");
	                	}
	                	String path = dir+"SRRFED"+tit+".tiff";
	                	IJ.saveAs(srrfed, "Tiff", path);
	                	srrfed.hide();
	                	srrfed.close();
	                	// Now we need to upload the image
	                	IJ.log(""+om.getDatasetID());
	                	om.uploadImageToDataset(srrfed, path, om.getDatasetID()); // we really need to get the dataset of the image.
                	}
                	
        		} catch (Exception e) {
                	IJ.log("Error Loading image "+data.getId());
                	IJ.log(e.toString());
                	IJ.log(e.getLocalizedMessage());
                	IJ.log(e.getMessage());
                   	StackTraceElement[] t = e.getStackTrace();
                   	for (int i=0;i<t.length;i++){
                   		IJ.log(t[i].toString());
                   	}
        		}
    		}
    	}
    	return lst;
	}
	
	/*private void uploadImage(ImagePlus imp) {
		JarFile jarfile=null;
		String home=null;
		CodeSource src =
                MainIJPlugin.class.getProtectionDomain().getCodeSource();
        File jarFile;
        String pluginDir = "";
        try {
            jarFile = new File(src.getLocation().toURI().getPath());
            jarfile = new JarFile(jarFile);
            pluginDir = jarFile.getParentFile().getPath();
            //read the config file from the jarFile
            configFile = Container.CONFIG_FILE;
            Enumeration<JarEntry> enu = jarfile.entries();
            Path dir = Files.createTempDirectory("jar-file");
            home = dir.toString();
            File configDir = new File(dir.toString()+File.separator+Container.CONFIG_DIR);
            configDir.mkdir();
            while (enu.hasMoreElements()) {
                JarEntry je = enu.nextElement();
                if (!je.isDirectory() && je.getName().endsWith(".xml")) {
                    //Extract config files from the jar
                    File f = new File(configDir.getAbsolutePath() + File.separator + je.getName());
                    try (InputStream is = jarfile.getInputStream(je)) {
                        if (je.getName().equals(configFile)) {
                            configFile = f.getName();
                        }
                        Files.copy(is, f.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }

        } catch (Exception e) {}
        try {
            container = Container.startupInPluginMode(home, configFile, LookupNames.IMAGE_J_IMPORT, pluginDir, null);
        } catch (StartupException e) {
            //showMessage(e.getPlugin());
        	e.printStackTrace();
        } finally {
        	onImageJClosing();
        }
    }*/
	
	
	
	/** Notifies that <code>ImageJ</code> is closing.*/
    private void onImageJClosing()
    {
        if (container == null) return;
        try {
            DataServicesFactory.getInstance(container).shutdown(null);
        } catch (Exception e) {
            LogMessage msg = new LogMessage();
            msg.println("Exit Plugin:"+UIUtilities.printErrorText(e));
            if (IJ.debugMode) IJ.log(msg.toString());
            msg.close();
        }
    }
	
	private void setLogindata() {
		os = new OMEROServer(getServer(), getPort());
		//server=os.host;
		credentials = new OMEROCredentials(getUser(), getPassword());
		credentials.setEncrypted(true);
	}
	/**
	 * runs the pixelcount plugin and adds the data to OMERO
	 */
	private void pixelcount() {
		
		OmeroConnectAndAttach<T> ocad = new OmeroConnectAndAttach<T>(); 
		//needs to be split to seperately analyse each image
        //ArrayList<ImagePlus> imps = om.getDatasetImages();
    	//instead we get the collection
    	Collection<ImageData> images=null;
		try {
			images = ocad.getImages(credentials, server, os);
		} catch (Exception e1) {
			e1.printStackTrace();
		}
		
    	ResultsTable combineResults=new ResultsTable();
    	if (images!=null){
        	Iterator<ImageData> image = images.iterator(); 
        	int counter=0; 
        	GenericDialog gd = new GenericDialog("Settings");
    		gd.addMessage("For multilayered tifs numerically fill\nin the channel you want to analyse");
    		gd.addNumericField("Channel to analyse:", 1, 0); 
    		gd.showDialog();
    		int Channel = (int)gd.getNextNumber();
    		double totalArea=0;
    		double totalIntDen=0;
            while (image.hasNext()) {
            	counter++;
                ImageData data = image.next();
                try {
                	setLogWindowSizeAndLocation();
                } catch (NullPointerException e){
                	IJ.log("");
                	setLogWindowSizeAndLocation();
                }

                IJ.log("Loading image "+counter+" of "+images.size());
                // here we load all single images, can be too much data
                try {
                	ImagePlus timp = ocad.openImagePlus(data.getId(), data);
            		//pc.ChannelChoice=Channel;
	                ResultsTable rt2 = Pixel_counter.getOmeroData(timp,Channel);
	                rt2.show("data"+counter);
            		//Roi[] rois = pc.getRois(timp);
            		//double []TPI=pc.getTotalPictureData(timp);
            		//ResultsTable data = getResultsFromRois(rois,imp,TPI);

	                //rt2.show("returned data");
	                // here we need to add this data to the image
	                ocad.attachDataToImage(rt2, 2,data); // this fails though tables are filled?
	                //how do we combine all the results to a total table?
	                combineResults.incrementCounter();
	                combineResults.addValue("Title", timp.getTitle());
	                combineResults.addValue("Area", rt2.getValue("Area", rt2.getCounter()-3));
	                combineResults.addValue("Integrated Density", rt2.getValue("Integrated Density", rt2.getCounter()-3));
	                totalArea+=rt2.getValue("Area", rt2.getCounter()-3);
	                totalIntDen+=rt2.getValue("Integrated Density", rt2.getCounter()-3);
                } catch (Exception e) {
                	 IJ.log("Error Loading image "+counter+" of "+images.size());
                	 IJ.log(e.toString());
                	 IJ.log(e.getLocalizedMessage());
                	 IJ.log(e.getMessage());
                    	StackTraceElement[] t = e.getStackTrace();
                    	for (int i=0;i<t.length;i++){
                    		IJ.log(t[i].toString());
                    	}
                }
            	// here we have the image, and we can analyse and attach data}

            }
            combineResults.incrementCounter();
            combineResults.addValue("Title", "Total");
            combineResults.addValue("Area", totalArea);
            combineResults.addValue("Integrated Density", totalIntDen);
            ocad.attachDataToDataset(combineResults,1);
            ocad.closeSession();
        } else {
        	IJ.log("No images loaded");
        }
        //combineResults.show("Results");
	}
	
	
	/**
	 * @return gets the command clicked in FIJI
	 */
	private String getCmnd() {
		ImageJ imageJ = IJ.getInstance();
        MenuBar b = imageJ.getMenuBar();
        Menu m = b.getMenu(5); // This gets the 6th menu, which normally is plugins
        String cmnd="";
		for (int i=0;i<m.getItemCount();i++){
			if (m.getItem(i).getLabel().equals("LeidenUniv")){ //meaning we read all plugins from LeidenUniv
				MenuItem cmi=m.getItem(i); // these most likely need to go in a list that gets adapted if we change the first group
				// this would mean we can just adapt the plugins we want to work with for omero
				Menu lu =(Menu)cmi;
				// determine menu count
				String [] submenus = new String[lu.getItemCount()]; // Might need to check for plugins in the root of this folder
				plugins = new String[lu.getItemCount()][];
				MenuItem[][] pluginItems = new MenuItem[lu.getItemCount()][];
				//IJ.log(""+lu.getItemCount());
				for (int j=0;j<lu.getItemCount();j++){
					
					submenus[j]=lu.getItem(j).getLabel();
					if (submenus[j]!="-") { // checks if there are seperators present
						MenuItem omp=lu.getItem(j);
						Menu ompm =(Menu)omp; // this goes wrong now? why // this fails on the seperation bar, because there is no submenu
						MenuItem[] omeitems = new MenuItem[ompm.getItemCount()];
						String [] OmeroList = new String[ompm.getItemCount()];
						for (int k=0;k<ompm.getItemCount();k++){
							omeitems[k]=ompm.getItem(k);
							OmeroList[k]=ompm.getItem(k).getLabel();
						}
						plugins[j]=OmeroList;
						pluginItems[j]=omeitems;
					} else {
						plugins[j]=new String[]{"-"};
						pluginItems[j] = new MenuItem[0];
					}
				}
				GenericDialog gd = new GenericDialog("Choose your plugin");
				gd.addChoice("Choose plugin folder",submenus,submenus[0]);
				gd.addChoice("Choose plugin to run",plugins[0],plugins[0][0]);
				gd.addDialogListener(this);
				Component [] cps =gd.getComponents();
				cps[1].setSize(250, 10);
				cps[3].setSize(250, 10);
				gd.showDialog();
				if (gd.wasCanceled()) {
					return cmnd;
				}
				
				int Folderchoice = gd.getNextChoiceIndex();
				int pluginchoice = gd.getNextChoiceIndex();
				cmnd= pluginItems[Folderchoice][pluginchoice].getActionCommand();
				return cmnd;
			}
		}
    	return cmnd;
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