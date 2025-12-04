/*
 * To the extent possible under law, the ImageJ developers have waived
 * all copyright and related or neighboring rights to this tutorial code.
 *
 * See the CC0 1.0 Universal license for details:
 *     http://creativecommons.org/publicdomain/zero/1.0/
 */

package LeidenUniv.Omero;

import fr.igred.omero.Client;
import fr.igred.omero.exception.AccessException;
import fr.igred.omero.exception.OMEROServerError;
import fr.igred.omero.exception.ServiceException;
import fr.igred.omero.meta.ExperimenterWrapper;

import java.awt.AWTEvent;
import java.awt.Choice;
import java.awt.Component;
import java.awt.geom.Point2D;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.concurrent.ExecutionException;

import org.scijava.ItemIO;
import org.scijava.command.Command;
import org.scijava.command.ContextCommand;
import org.scijava.log.LogService;
import org.scijava.plugin.Parameter;
import org.scijava.plugin.Plugin;
import org.scijava.widget.TextWidget;

import fr.igred.omero.exception.AccessException;
import fr.igred.omero.exception.OMEROServerError;
import fr.igred.omero.exception.ServiceException;
import fr.igred.omero.repository.DatasetWrapper;
import ij.ImagePlus;
import ij.gui.DialogListener;
import ij.gui.GenericDialog;
import ij.gui.Roi;
import ij.measure.ResultsTable;
import ij.process.FloatPolygon;
import ij.IJ;

import loci.plugins.BF;
import loci.plugins.in.DisplayHandler;
import loci.plugins.in.ImagePlusReader;
import loci.plugins.in.ImportProcess;
import loci.plugins.in.ImporterOptions;
import loci.plugins.in.ImporterPrompter;

import net.imagej.ImageJ;
import net.imagej.omero.DefaultOMEROService;
import net.imagej.omero.OMEROCredentials;
import net.imagej.omero.OMEROException;
import net.imagej.omero.OMEROServer;
import net.imagej.omero.OMEROSession;
import net.imagej.patcher.LegacyInjector;
import net.imglib2.type.numeric.RealType;

import omero.ServerError;
import omero.api.RawFileStorePrx;
import omero.gateway.Gateway;
import omero.gateway.SecurityContext;
import omero.gateway.ServerInformation;
import omero.gateway.exception.DSAccessException;
import omero.gateway.exception.DSOutOfServiceException;
import omero.gateway.facility.BrowseFacility;
import omero.gateway.facility.DataManagerFacility;
import omero.gateway.facility.ROIFacility;
import omero.gateway.facility.TablesFacility;
import omero.gateway.facility.TablesFacilityHelper;
import omero.gateway.model.DataObject;
import omero.gateway.model.DatasetData;
import omero.gateway.model.ExperimenterData;
import omero.gateway.model.GroupData;
import omero.gateway.model.ImageData;
import omero.gateway.model.PolygonData;
import omero.gateway.model.ProjectData;
import omero.gateway.model.ROIData;
import omero.gateway.model.ShapeData;
import omero.gateway.model.TableData;
import omero.gateway.model.TableDataColumn;
import omero.grid.StringColumn;
import omero.model.ChecksumAlgorithm;
import omero.model.ChecksumAlgorithmI;
import omero.model.DatasetAnnotationLinkI;
import omero.model.FileAnnotation;
import omero.model.FileAnnotationI;
import omero.model.ImageAnnotationLink;
import omero.model.ImageAnnotationLinkI;
import omero.model.OriginalFile;
import omero.model.OriginalFileI;
import omero.model.ProjectAnnotationLinkI;
import omero.model.enums.ChecksumAlgorithmSHA1160;

@Plugin(type = Command.class, menuPath = "Plugins>LeidenUniv>OMERO>Open Dataset")
public class OmeroConnectAndAttach<T extends RealType<T>> extends ContextCommand implements DialogListener{
	
	static {
		LegacyInjector.preinit();
	}
	
	@Parameter
	private LogService log;

	@Parameter
	private DefaultOMEROService omeroService;
	
	@Parameter(type = ItemIO.OUTPUT)
	//private Dataset mydataset;
	
	private OMEROCredentials credentials;
	private BrowseFacility browser;
	private long dataChoice, cUid;
	private SecurityContext ctx;
	private Object[] groupsetarray;
	private String [] gNames, gSortedNames;
	private String [] pNames, pSortedNames;
	private String [] uNames, uSortedNames;
	private String [] sets, SortedSets; 
	private long [] gIds, uIds;
	private int prevgchoice, prevpchoice,schoice, prevuchoice, suchoice;
	private Collection<ProjectData> pjd=null;
	private long [] dataSetIds=null;
	private Object[] dsda;
	private Gateway mygateway;
	private OMEROServer Oserver;
	private OMEROSession session;
	private ExperimenterData ED;
	private ServerInformation si;
	String host;
	private Client client;
	@Parameter
	private String server = "localhost";
	@Parameter
	private int port = 4064;
	@Parameter
	private String user;
	@Parameter(style = TextWidget.PASSWORD_STYLE,persist=false)
	private String password;
	
	/**
	 * @return Server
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
	 * @return username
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
	@Override
	public void run() {
		try {
			// Connect to OMERO.
	        //mygateway = connectToOMERO();
	        // Get image collection by user selection
			Oserver = new OMEROServer(getServer(), getPort());
			host=Oserver.host;
			credentials = new OMEROCredentials(getUser(), getPassword());
	        Collection <ImageData> images = getImages(credentials, host, Oserver);
	        // optionally display all images
	        displayDataset(images);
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
	}
	
	/**
	 * closes the session
	 */
	public void closeSession() {
		mygateway.disconnect();
		session.close();
	}
	
	/**
	 * @param args not used, method only for testing
	 */
	public static void main(String[] args) {
		ImageJ ij = new ImageJ();
		ij.ui().showUI();
		ij.command().run(OmeroConnectAndAttach.class, true);
	}
	
	/**
	 * @return the OmeroConnectAndAttach instance
	 */
	public OmeroConnectAndAttach<T> getOmeroConnection() {
		final ImageJ ij = new ImageJ();
		ij.ui().showUI();
		ij.command().run(OmeroConnectAndAttach.class, true);
		client = new Client(mygateway,ctx,new ExperimenterWrapper(session.getExperimenter()));
		//client = new Client();
		return this;
	}

	/**
	 * @param oc omerocredentials
	 * @param h hostaddress
	 * @param s Omeroserver
	 * @return collection of imagedata
	 * @throws Exception of OmeroException
	 */
	public Collection<ImageData> getImages(OMEROCredentials oc, String h, OMEROServer s)
	            throws Exception
	    {
			credentials = oc;
			Oserver =s;
			host=h;
			mygateway = connectToOMERO(Oserver, oc);
	        browser = mygateway.getFacility(BrowseFacility.class);
	        ED = mygateway.getLoggedInUser();
	        si = new ServerInformation (h,4064);
	        
	        cUid= ED.getId();
	        List<GroupData> lgd = ED.getGroups(); // get all groups you have access to
	        GroupData gd1= lgd.get(0);
	        ctx = new SecurityContext(gd1.getId());
	        ctx.setExperimenter(ED);
	        ctx.setServerInformation(si);
	        Set<GroupData> groupset = browser.getAvailableGroups(ctx, ED);
	        groupsetarray = groupset.toArray();

//	        Iterator<GroupData> gIt=lgd.iterator(); 
	        gIds= new long[groupsetarray.length];
	        gNames = new String[groupsetarray.length];
	        gSortedNames = new String[groupsetarray.length];
	        
	        
	        for (int g=0;g<groupsetarray.length;g++) {
	        	GroupData gda= (GroupData)groupsetarray[g];
	        	gNames[g]=(gda.getName());
				gSortedNames[g]=(gda.getName());
				gIds[g]=gda.getId();
	        }
			
			GroupData grd2= (GroupData)groupsetarray[0];
			Set<ExperimenterData> users = grd2.getExperimenters();
	        //IJ.log(""+users.size());
	        uIds= new long[users.size()];
	        if (users.size()<2) {
	        	uNames = new String[] {"All"};
	        } else {
	        	Iterator<ExperimenterData> uIt=users.iterator();
	        	
	        	uNames = new String[users.size()];
	        	uSortedNames = new String[users.size()];
	        	int u=0;
		        while (uIt.hasNext()){// to select projects
		        	ExperimenterData ud=uIt.next();
					uNames[u]=ud.getUserName();
					uSortedNames[u]=ud.getUserName();
					uIds[u]=ud.getId();
					u++;
		        }
	        }	
	        
	        pjd = browser.getProjects(ctx);//, user.getId()); // this can be used to get the users data specifically
	        if (pjd.size()<1){
	        	pNames = new String []{"All"};
	        } else {
	        	Iterator<ProjectData> pIt=pjd.iterator();
	        	long [] pIds= new long[pjd.size()];
	        	pNames = new String[pjd.size()];
	        	pSortedNames = new String[pjd.size()];
	        	int p=0;
		        while (pIt.hasNext()){// to select projects
		        	ProjectData pd=pIt.next();
					pNames[p]=pd.getName();
					pSortedNames[p]=pd.getName();
					pIds[p]=pd.getId();
					p++;
		        }
	        }
	        Set<DatasetData> dsd;
	        ProjectData cP;
			Object[] pArr=pjd.toArray();
			//IJ.log(""+pArr.length);
			Iterator<DatasetData> SetIterator;
			int c=0;
			if(pArr.length>0) {
				cP=(ProjectData)pArr[0];
				 dsd = cP.getDatasets();
			} else {
				dsd=null;
			}
	        if (dsd==null||dsd.size()<1){
				sets = new String[]{"All"};
	        } else {
	        	sets = new String[dsd.size()];
	        	SortedSets = new String[dsd.size()];
	        	SetIterator = dsd.iterator();
	           	dsda = dsd.toArray();
	            dataSetIds= new long [dsd.size()];
	            
	            
	            while (SetIterator.hasNext()){
	    			DatasetData da = SetIterator.next();
	    			sets[c]=da.getName();
	    			SortedSets[c]=da.getName();
	    			dataSetIds[c]=da.getId();
	    			c++;
	    		}
	        }
	        if (SortedSets!=null ) {
	        	Arrays.sort(SortedSets);
	        	//IJ.log("Sorting sets");
	        } else {
	        	SortedSets = new String[1];
	        	SortedSets[0]="No Datasets";
	        }
	        if (pSortedNames==null) {
	        	pSortedNames = new String[1];
	        	pSortedNames[0]="No Projects";
	        } else if (pSortedNames.length>1) {
	        	Arrays.sort(pSortedNames);
	        }
	        if (gSortedNames.length>1) {
	        	Arrays.sort(gSortedNames);
	        }
	        if (uSortedNames==null){
	        	uSortedNames = new String[1];
	        	uSortedNames[0]="No Users";
	        } else if (uSortedNames.length>1) {
	        	Arrays.sort(uSortedNames);
	        }
	        
	        
	        GenericDialog gd = new GenericDialog("Select Group/User/Project/Dataset");
	        gd.addDialogListener(this);
	        gd.addChoice("Group", gSortedNames,gSortedNames[0]);
	        // here we can add user
	        gd.addChoice("User", uSortedNames,ED.getUserName());
	        gd.addChoice("Project", pSortedNames,pSortedNames[0]);
	        gd.addChoice("Dataset", SortedSets,SortedSets[0]); //nullpointer? 
	        prevpchoice=-1;
	        prevgchoice=-1;
	        prevuchoice=-1;
	        dialogItemChanged(gd,null);
	        gd.showDialog();
	        
	        if (gd.wasCanceled()){
	        	return null;
	        }
	        @SuppressWarnings("unused")
			int gchoice = gd.getNextChoiceIndex();
	        gd.getNextChoiceIndex();
	        int pchoice = gd.getNextChoiceIndex();
	        schoice = gd.getNextChoiceIndex();
	        
	        //IJ.log(""+gchoice+","+pchoice+","+schoice);

	        
	        //after all the choice load the right images
			pArr=pjd.toArray();
			int puchoice;
			if (pchoice>-1) {
				String pString = pSortedNames[pchoice];
				puchoice = Arrays.asList(pNames).indexOf(pString);
			} else {
				puchoice=0;
			}
			
			if (schoice==-1) {
				schoice=0;
			}
			
			
			cP=(ProjectData)pArr[puchoice]; //indexoutofboundsexception
	        dsd = cP.getDatasets();
	         if (dsd.size()<1){
	        	IJ.showMessage("This Project contains no Datasets");
	        	return null;
	        }
	       	SetIterator = dsd.iterator();
	       	
	       	dsda = dsd.toArray();
	       	sets = new String[dsd.size()];
	        long [] dataSetIds= new long [dsd.size()];
	        c=0;
	        while (SetIterator.hasNext()){
				DatasetData da = SetIterator.next();
				sets[c]=(da.getName());
				SortedSets[c]=(da.getName()); // this now gives an error indexoutofbounds
				dataSetIds[c]=da.getId();
				c++;
			}
	        Arrays.parallelSort(SortedSets);
	        String sString = SortedSets[schoice];
	        suchoice = Arrays.asList(sets).indexOf(sString);
	        List<Long> ids = Arrays.asList(dataSetIds[suchoice]); //this is based on the dataset value, also indexoutofbounds
	        dataChoice=dataSetIds[suchoice];
	        @SuppressWarnings({ "unchecked", "rawtypes" })
			Collection<Long> idc =(Collection)ids;
	        Collection<ImageData> images = browser.getImagesForDatasets(ctx, idc);
	        
	        //credentials.setGroupID(((DatasetData)dsda[suchoice]).getGroupId());
	        //gateway.connect(credentials);
	        if (images.size()<1){
	        	IJ.showMessage("This Dataset contains no Images");
	        	return null;
	        }
	        
	        return images;
	    }
	/**
	 * Used when selectin the right dataset
	 */
	@Override
	public boolean dialogItemChanged(GenericDialog dlog, AWTEvent ev){ // this happens when something is changed in the dataset selection menu

		Component [] cps =dlog.getComponents();
        int gchoice=0;
        int pchoice=0;
        int uchoice=0;
        @SuppressWarnings("unused")
		boolean noprojects=false;
		
		//IJ.log("prevg "+prevgchoice+", "+((Choice)cps[1]).getSelectedIndex());
        //IJ.log("prevu "+prevuchoice+", "+((Choice)cps[3]).getSelectedIndex());
        //IJ.log("prevp "+prevpchoice+", "+((Choice)cps[5]).getSelectedIndex());
		for (int i=0;i<cps.length;i++){ // run through all components
			switch (i){
				case 0:
					//this is the string group in the display, cannot change
				break;
				case 1: // a group change happened
					gchoice = ((Choice)cps[i]).getSelectedIndex(); // get the current groupchoice
					cps[i].setSize(180,10);
					if (prevgchoice!=gchoice){
						uchoice=0; // always reset to the first user on a group change
					}
				break;
				case 2://this is the string User in the display, cannot change
				break;
				case 3:
					uchoice = ((Choice)cps[i]).getSelectedIndex(); // get the current user choice
					cps[i].setSize(180,10);
					if (prevgchoice!=gchoice){ // we need to load new users
						try {
							String gString =gSortedNames[gchoice]; // gets the groupchoice
							int guchoice =Arrays.asList(gNames).indexOf(gString); // gets the index of this choice in the id array
							String uString =uSortedNames[uchoice];
							int uuchoice =Arrays.asList(uNames).indexOf(uString);
							if (uuchoice<0) { // if the user does not exist in the list then the first one is chosen
								uuchoice=0;
							}
							//IJ.log(gString);
							ctx = new SecurityContext(gIds[guchoice]);
					        ctx.setExperimenter(ED);
					        ctx.setServerInformation(si);
							cUid = uIds[uuchoice]; // error sometimes?
							
							GroupData grd2= (GroupData)groupsetarray[guchoice];
							Set<ExperimenterData> users = grd2.getExperimenters();
					        
							uIds= new long[users.size()];
					        ((Choice)cps[i]).removeAll();
					        if (users.size()<1){
					        	((Choice)cps[i]).add("No Users");
					        	((Choice)cps[i+2]).removeAll();
					        	((Choice)cps[i+2]).add("No Projects");
					        	((Choice)cps[i+4]).removeAll();
					        	((Choice)cps[i+4]).add("No Datasets");
					        	noprojects=true;
					        	return false;
					        }
					        Iterator<ExperimenterData> uIt=users.iterator();
					        int u=0;
					        ArrayList<String> newchoices=new ArrayList<String>();
					        while (uIt.hasNext()){// to select projects
					        	ExperimenterData ud=uIt.next();
					        	//((Choice)cps[i]).add(pd.getName()); need to replace this with an ordered version
					        	newchoices.add(ud.getUserName());
								// new choices need to be sorted
								uIds[u]=ud.getId();
								u++;
					        }
							String [] newstrings=new String [newchoices.size()];
							uNames=new String [newchoices.size()];
							for (int k=0;k<newchoices.size();k++) {
								newstrings[k]=newchoices.get(k);
								uNames[k]=newchoices.get(k);
							}

							Arrays.sort(newstrings);
					        for (int j=0;j<newstrings.length;j++) {
					        	((Choice)cps[i]).add(newstrings[j]);
					        }
					        uSortedNames=newstrings;
					        
						} catch (Exception e){
							IJ.log(e.getMessage());
				        	StackTraceElement[] t = e.getStackTrace();
				        	for (int k=0;k<t.length;k++){
				        		IJ.log(t[k].toString());
				        	}
						}
					} 
				break;
				case 4:
					//this is the string of projects , cannot change
				break;
				case 5:
					pchoice = ((Choice)cps[i]).getSelectedIndex();
					uchoice = ((Choice)cps[i-2]).getSelectedIndex(); // should not be needed since it gets updated with i=3
					cps[i].setSize(180,10);
					String uString =uSortedNames[uchoice];
					int uuchoice =Arrays.asList(uNames).indexOf(uString);
					if (uuchoice<0) { // if the user does not exist in the list then the first one is chosen
						uuchoice=0;
					}
					cUid = uIds[uuchoice];
					if (prevgchoice!=gchoice || prevuchoice!=uchoice){
						//IJ.log("Changing menu 2 :gchoice" +gchoice+","+prevgchoice);
						try {
							String gString =gSortedNames[gchoice];
							int guchoice =Arrays.asList(gNames).indexOf(gString);
							//IJ.log(gString);
							ctx = new SecurityContext(gIds[guchoice]);
					        ctx.setExperimenter(ED);
					        ctx.setServerInformation(si);

					        pjd = browser.getProjects(ctx, cUid);//, user.getId());
					        // this does not work with the user id present
					        //pArr=pjd.toArray();
					        //IJ.log("group id "+gIds[gchoice]+", size "+pjd.size());
					        ((Choice)cps[i]).removeAll();
					        if (pjd.size()<1){
					        	((Choice)cps[i]).add("No Projects");
					        	((Choice)cps[i+2]).removeAll();
					        	((Choice)cps[i+2]).add("No Datasets");
					        	prevpchoice=pchoice;
					        	prevgchoice=gchoice;
					    		prevuchoice=uchoice;
					        	noprojects=true;
					        	return false;
					        }
					        Iterator<ProjectData> pIt=pjd.iterator();
					        long [] pIds= new long[pjd.size()];
					        int p=0;
					        ArrayList<String> newchoices=new ArrayList<String>();
					        while (pIt.hasNext()){// to select projects
					        	ProjectData pd=pIt.next();
					        	//((Choice)cps[i]).add(pd.getName()); need to replace this with an ordered version
					        	newchoices.add(pd.getName());
								// new choices need to be sorted
								pIds[p]=pd.getId();
								p++;
					        }
							String [] newstrings=new String [newchoices.size()];
							pNames=new String [newchoices.size()];
							for (int k=0;k<newchoices.size();k++) {
								newstrings[k]=newchoices.get(k);
								pNames[k]=newchoices.get(k);
							}

							Arrays.sort(newstrings);
					        for (int j=0;j<newstrings.length;j++) {
					        	((Choice)cps[i]).add(newstrings[j]);
					        }
					        pSortedNames=newstrings;
					        
						} catch (Exception e){
							IJ.log(e.getMessage());
				        	StackTraceElement[] t = e.getStackTrace();
				        	for (int k=0;k<t.length;k++){
				        		IJ.log(t[k].toString());
				        	}
						}
						
					}
				break;
				case 6://this is the string dataset in the display, cannot change
				break;
				case 7:
					cps[i].setSize(180,10);
					//schoice = ((Choice)cps[i]).getSelectedIndex();
					if (pjd!=null){
						if (prevpchoice!=pchoice || prevgchoice!=gchoice ||prevuchoice!=uchoice){
							if (prevgchoice!=gchoice||prevuchoice!=uchoice) {
								pchoice=0;
							}
							//IJ.log(""+pSortedNames.length);
							String pString = pSortedNames[pchoice];
							int puchoice = Arrays.asList(pNames).indexOf(pString);
							if (puchoice==-1) {
								puchoice=0;
							}
							//IJ.log(""+pString);
							Object[] pArr=pjd.toArray();
							ProjectData cP=(ProjectData)pArr[puchoice];
					        Set<DatasetData> dsd = cP.getDatasets();
					        ((Choice)cps[i]).removeAll();
					        if (dsd.size()<1){
						        ((Choice)cps[i]).add("No Datasets");
						        //IJ.log("pjs" +pjd.size());
						        //IJ.log("doing this");
					        } 
					       	Iterator<DatasetData> SetIterator = dsd.iterator();
					       	long [] dataSetIds= new long [dsd.size()];
					        int c=0;
					        ArrayList<String> newchoices=new ArrayList<String>();
					        while (SetIterator.hasNext()){
								DatasetData da = SetIterator.next();
								//((Choice)cps[i]).add(da.getName());
								newchoices.add(da.getName());
								dataSetIds[c]=da.getId();
								c++;
							}
					        String [] newstrings=new String [newchoices.size()];
							sets=new String [newchoices.size()];
							for (int k=0;k<newchoices.size();k++) {
								newstrings[k]=newchoices.get(k);
								sets[k]=newchoices.get(k);
							}
							Arrays.sort(newstrings);
					        for (int j=0;j<newstrings.length;j++) {
					        	((Choice)cps[i]).add(newstrings[j]);
					        }
					        SortedSets=newstrings;
						}
					    
					} 
				break;
				case 8:
				break;
			}
		}
		prevpchoice=pchoice;
		prevgchoice=gchoice;
		prevuchoice=uchoice;
		return true;
	}
	/**
	 * @param imageId the image id to be opened
	 * @param data the connected imagedata
	 * @return the imageplus containing the image
	 * @throws Exception of OmeroException
	 */
	public ImagePlus openImagePlus(Long imageId, ImageData data) //should be able to construct a general class for this!
        throws Exception
    {
		
		String credentialsName ="location=[OMERO] open=[omero:server=";
		credentialsName += host;
		credentialsName +="\nuser=";
		credentialsName +=credentials.getUser();
		credentialsName +="\npass=";
		credentialsName +=credentials.getPassword();
		credentialsName +="\ngroupID=";
		credentialsName +=data.getGroupId();
		credentialsName +="\niid=";
		credentialsName +=imageId;//739590;
		credentialsName +="]";
		credentialsName +=" windowless=true ";
		ImagePlus[] imps = null;
	  	BF.debug("parse core options");
	  	ImporterOptions options = new ImporterOptions();
	    options.loadOptions();
	    options.parseArg(credentialsName);
	    options.checkObsoleteOptions();
			ImportProcess process = new ImportProcess(options);
  		BF.debug("display option dialogs");
  		new ImporterPrompter(process);
  		process.execute();
  		BF.debug("display metadata");
  		DisplayHandler displayHandler = new DisplayHandler(process);
  		displayHandler.displayOriginalMetadata();
  		displayHandler.displayOMEXML();
  		BF.debug("read pixel data");
  		ImagePlusReader reader = new ImagePlusReader(process);
  		//if (options.isViewNone()) return null;
  	    if (!options.isQuiet()) reader.addStatusListener(displayHandler);
  	    imps = reader.openImagePlus();
      	ImagePlus imp = imps[0];
		//imp.show();
		return imp;
        
   }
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
		return mygateway;
	}
	/**
	 * @param images Shows all images in an image collection
	 */
	public void displayDataset(Collection<ImageData> images) {
		if (images!=null){
        	Iterator<ImageData> image = images.iterator();
        	//ImageData data = image.next();
        	 while (image.hasNext()) {
        		 ImageData data = image.next();
        			IJ.log("Loading "+data.getName());
        		 try {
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
	                }
        	 }
    	}
        // lets see if we can load all data.
		IJ.log("Data loaded.");
	}
	public void attachDataToImage(ResultsTable rt, int stringcolumns, DataObject target) {
		TableData omeroTable=convertResultsTable(rt,stringcolumns);
       	//IJ.log(omeroTable.toString());
       	// The way things are added are via TablesFacility
       	try {
       		final TablesFacility tablesFacility = mygateway.getFacility(TablesFacility.class);
       		//tablesFacility.addTable(ctx, (DatasetData)dsda[schoice], "Dataset Summary", omeroTable);
       		//IJ.log(ctx.toString());
       		//IJ.log(target.toString());
       		//IJ.log(omeroTable.toString());
       		tablesFacility.addTable(ctx, target, "Image Data", omeroTable);
       	} catch (Exception e) {
       		IJ.log(e.getMessage());
        	StackTraceElement[] t = e.getStackTrace();
        	for (int i=0;i<t.length;i++){
        		IJ.log(t[i].toString());
        	}
       	}
    }
	public TableData convertResultsTable(ResultsTable rt, int stringcolumns) {
		String [] headings5 = new String[stringcolumns];
		//String [] headingtitles = new String[stringcolumns];
    	headings5 = rt.getHeadings(); // returns some nulls which crashes the upload
    	//headingtitles = rt.getHeadingsAsVariableNames();
    	TableDataColumn[] tdc = new TableDataColumn[headings5.length];
    	//Double[][] data2omero=new Double[rt.size()][headings5.length-1]; seems to be the wrong way around?
    	Object[][] data2omero=new Object[headings5.length][rt.getCounter()]; 
    	for (int i=0;i<headings5.length;i++) {
    		//IJ.log(headingtitles[i]);
    		if (i<stringcolumns) { // for the string columns
    			//int size=0;
    			// here we could optimize the string lenghts
    			/*for (int k=0;k<rt.getCounter();k++) {
            		if (rt.getStringValue(headings5[i], k).length()>size) {
            			size= rt.getStringValue(headings5[i], k).length();
            		}
    			}*/
    			// now we have the max length
    			//the column can be created using the right size.
    			tdc[i]=new TableDataColumn(headings5[i],headings5[i], i, String.class);
    			String [] strings = new String [rt.getCounter()];
    			for (int j=0;j<rt.getCounter();j++) {
        			String da =rt.getStringValue(headings5[i], j);
    				data2omero[i][j]=da;
        			strings[j]=da;
        			//IJ.log(headings5[i+1]+" "+rt.getValue(headings5[i+1], j));
        		}
    			//StringColumn sc = new StringColumn(headingtitles[i], headingtitles[i],size,strings);
    			//now we have the right size Stringcolumn but we cannot add that to a TableData
    			// SInce that has to be called with TableDataColumns
    			//we cannot convert StringColumn to TableDataColumn either
   				//tdc [i] = strings;	
    			
    		} else {
	    		tdc[i]=new TableDataColumn(headings5[i],headings5[i], i, Double.class);
	    		for (int j=0;j<rt.getCounter();j++) {
	    			Double d =rt.getValue(headings5[i], j);
					data2omero[i][j]=d;
	    			//IJ.log(headings5[i+1]+" "+rt.getValue(headings5[i+1], j));
	    		}
    		}
    	}
    	TableData omeroTable = new TableData(tdc, data2omero);
    	return omeroTable;
	}
	public void attachDataToImage(ResultsTable rt, int stringcolumns, DataObject target, String title) {
    	TableData omeroTable = convertResultsTable(rt,stringcolumns);
        // dos.uploadTable(ol,"TestData",rt2,imageId);
       	// gives an error caused by AbstractConverService, so lets try without converting.
       	// The uploadTable uses the convertservice so we need to skip that
       	// The way things are added are via TablesFacility
       	try {
       		final TablesFacility tablesFacility = mygateway.getFacility(TablesFacility.class);
       		//tablesFacility.addTable(ctx, (DatasetData)dsda[schoice], "Dataset Summary", omeroTable);
       		tablesFacility.addTable(ctx, target, title, omeroTable);
       	} catch (Exception e) {
       		IJ.log(e.getMessage());
        	StackTraceElement[] t = e.getStackTrace();
        	for (int i=0;i<t.length;i++){
        		IJ.log(t[i].toString());
        	}
       	}
    }
	/**
     * @param rt Resultstable to add
     * @param stringcolumns number of string columns in the table
     */
    public void attachDataToDataset(ResultsTable rt, int stringcolumns) {
       	TableData omeroTable = convertResultsTable(rt,stringcolumns);
       	// The way things are added are via TablesFacility
       	try {
       		final TablesFacility tablesFacility = mygateway.getFacility(TablesFacility.class);
       		tablesFacility.addTable(ctx, (DatasetData)dsda[schoice], "Dataset Summary", omeroTable);
       	} catch (Exception e) {
       		IJ.log(e.toString());
       		IJ.log(e.getMessage());
        	StackTraceElement[] t = e.getStackTrace();
        	for (int i=0;i<t.length;i++){
        		IJ.log(t[i].toString());
        	}
       	}
    }
    /**
     * @param rt Resultstable to add
     * @param stringcolumns number of string columns in the table
     * @param title title of the attached table
     */
    public void attachDataToDataset(ResultsTable rt, int stringcolumns, String title) {
       	TableData omeroTable = convertResultsTable(rt, stringcolumns);
       	// The way things are added are via TablesFacility
       	try {
       		final TablesFacility tablesFacility = mygateway.getFacility(TablesFacility.class);
       		tablesFacility.addTable(ctx, (DatasetData)dsda[suchoice], title, omeroTable);
       	} catch (Exception e) {
       		IJ.log(e.getMessage());
        	StackTraceElement[] t = e.getStackTrace();
        	for (int i=0;i<t.length;i++){
        		IJ.log(t[i].toString());
        	}
       	}
    }
    /**
	 * @param file the file to attach
	 * @param description a description of the file
	 * @param NAME_SPACE_TO_SET the name space of the filtype you want to attach
	 * @param datatype the type of data to set the Mimetype
	 */
	public void attachFileToDataset(File file, String description, String NAME_SPACE_TO_SET, String datatype) {
		//now we have an original File in DB and raw data uploaded.
		//We now need to link the Original file to the image using
		//the File annotation object. That's the way to do it.
		DataManagerFacility dm;
			try {
				dm = mygateway.getFacility(DataManagerFacility.class);
			
			FileAnnotation fa = getFileAnnotation(file,description,NAME_SPACE_TO_SET,datatype,dm);
			//now the dataset and the annotation
			DatasetData d = (DatasetData)dsda[suchoice];
			DatasetAnnotationLinkI link = new DatasetAnnotationLinkI();
			//now link the image and the annotation
			link.setChild(fa);
			link.setParent(d.asDataset()); // this sets the link to the image
			
			//save the link back to the server.
				link = (DatasetAnnotationLinkI) dm.saveAndReturnObject(ctx, link);
			// o attach to a Dataset use DatasetAnnotationLink;
			} catch (ExecutionException | DSOutOfServiceException | DSAccessException e) {
				e.printStackTrace();
			}
	}
	/**
	 * @param file the file to attach
	 * @param description a description of the file
	 * @param NAME_SPACE_TO_SET the name space of the filtype you want to attach
	 * @param datatype the type of data to set the Mimetype
	 * @param image the image to attach it to
	 */
	public void attachFile(File file, String description, String NAME_SPACE_TO_SET, String datatype, ImageData image) {
		try {
			DataManagerFacility dm = mygateway.getFacility(DataManagerFacility.class);

			FileAnnotation fa = getFileAnnotation(file,description,NAME_SPACE_TO_SET,datatype,dm);

			//now link the image and the annotation
			ImageAnnotationLink link = new ImageAnnotationLinkI();
			link.setChild(fa);
			link.setParent(image.asImage()); // this sets the link to the image
			//save the link back to the server.
			link = (ImageAnnotationLink) dm.saveAndReturnObject(ctx, link);
			// o attach to a Dataset use DatasetAnnotationLink;
		} catch (ExecutionException|DSOutOfServiceException| DSAccessException e) {
			// Auto-generated catch block
			e.printStackTrace();
		} 
	}
	/**
	 * @param file File to attach
	 * @param description Description of the file
	 * @param NAME_SPACE_TO_SET the name space of the filetype you want to attach
	 * @param datatype the type of data to set the Mimetype
	 */ 
	public void attachFileToProject(File file, String description, String NAME_SPACE_TO_SET, String datatype) {
		try {
			DataManagerFacility dm = mygateway.getFacility(DataManagerFacility.class);
			FileAnnotation fa = getFileAnnotation(file,description,NAME_SPACE_TO_SET,datatype,dm);

			//now the dataset and the annotation
			ProjectData p = (ProjectData)pjd.toArray()[prevpchoice];
			//DatasetData d = (DatasetData)dsda[suchoice];
			ProjectAnnotationLinkI link = new ProjectAnnotationLinkI();
			//now link the image and the annotation
			link.setChild(fa);
			link.setParent(p.asProject()); // this sets the link to the image
			
			//save the link back to the server.
			link = (ProjectAnnotationLinkI) dm.saveAndReturnObject(ctx, link);
			// o attach to a Dataset use DatasetAnnotationLink;
		} catch (ExecutionException | DSOutOfServiceException | DSAccessException e) {
			e.printStackTrace();
		}
	}	
	/**
     * 
     * @param rois array of rois to attach
     * @param target data object target
     * @param name the name of the object
     */
	public void attachRoisToImage(Roi[] rois, DataObject target, String name) {
       	Collection<ROIData> roiList = roiArrayToCollection(rois);
       	try {
       		final ROIFacility RoiFacility = mygateway.getFacility(ROIFacility.class);
       		RoiFacility.saveROIs(ctx, target.getId(), roiList);
       	} catch (Exception e) {
       		IJ.log(e.getMessage());
        	StackTraceElement[] t = e.getStackTrace();
        	for (int i=0;i<t.length;i++){
        		IJ.log(t[i].toString());
        	}
       	}
    }
	/**
	 * turns roi[] into collection of ROIData
	 * @param rois the roi [] to convert
	 * @return the converted roi array as collection of ROIData
	 */
	public Collection<ROIData> roiArrayToCollection(Roi[] rois){
		/* we now have a ij.gui.Roi array which needs to be converted to a ROIData List
		// a single ROIData contains a list of ShapeData which we can add
		// a ShapeData can be a PolygonData
		// a Polygondata can be set to contain a List of Point2D s
		// A point2D can be created using a x and y coordinate
		 * 
		 * A Roi Array can be used to get getFloatPolygon
		 * each FloatPolygon contains npoints in an array of xpoints and ypoints
		 */

		ROIData rd = new ROIData();
		for (int i =0;i<rois.length;i++) {
			Roi cRoi = rois[i];
			FloatPolygon fp = cRoi.getFloatPolygon();
			ArrayList<Point2D.Double> pts = new ArrayList<Point2D.Double>();
			for (int j=0; j<fp.npoints;j++) {
				pts.add(new Point2D.Double(fp.xpoints[j],fp.ypoints[j]));
			}
			PolygonData pd = new PolygonData((List<Point2D.Double>)pts);
			pd.setText(cRoi.getName());
			pd.setZ(cRoi.getZPosition());
			rd.addShapeData((ShapeData)pd);
		}
		ArrayList<ROIData> rds = new ArrayList<ROIData>();
		rds.add(rd);
		return rds;
	}
	/**
	 * @return Arraylist of ImagePlus data
	 */
	public ArrayList<ImagePlus> getDatasetImages() { // First thing that is run from the main plugin
		ArrayList<ImagePlus> imps = new ArrayList<ImagePlus>();    
        try {
			mygateway = connectToOMERO(Oserver,credentials); // connects to omero
            Collection<ImageData> images = getImages(credentials,host, Oserver); //gets the collection
            //IJ.showMessage("Dataset id "+curDataset);
            if (images!=null){
            	Iterator<ImageData> image = images.iterator(); 
            	int counter=0;  
	            while (image.hasNext()) {
	            	
	            	counter++;
	                ImageData data = image.next();
	                IJ.log("Loading image "+counter+" of "+images.size());
	                // here we load all single images, can be too much data
	                ImagePlus timp = openImagePlus(data.getId(), data);
                	// here we have the image, and we can analyse and attach data}
	                imps.add(timp);
	            }
            }
        }catch (DSOutOfServiceException e){
        	 IJ.showMessage(e.getMessage());
 	    }catch (Exception e) {
        	IJ.log(e.getMessage());
        	IJ.log(e.getLocalizedMessage());
        	IJ.log(e.toString());
        	StackTraceElement[] t = e.getStackTrace();
        	for (int i=0;i<t.length;i++){
        		IJ.log(t[i].toString());
        	}
            IJ.showMessage("An error occurred while loading the image.");
        } 
        return imps;
    }
	/**
	 * @param file The file for which to get the annotation 
	 * @param description of the file
	 * @param NAME_SPACE_TO_SET the name space of the filetype you want to attach
	 * @param datatype the type of data to set the Mimetype
	 * @param dm the datamanagerfacility that is currently in use
	 * @return the created fileannotation for the file 
	 */
	public FileAnnotation getFileAnnotation(File file, String description, String NAME_SPACE_TO_SET, String datatype, DataManagerFacility dm){
		int INC = 262144;
		FileAnnotation fa = new FileAnnotationI();
		
		try {
			
			//create the original file object.
			OriginalFile originalFile = new OriginalFileI();
			originalFile.setName(omero.rtypes.rstring(file.getName()));
			originalFile.setPath(omero.rtypes.rstring(file.getPath()));
			originalFile.setSize(omero.rtypes.rlong(file.length()));
			final ChecksumAlgorithm checksumAlgorithm = new ChecksumAlgorithmI();
			checksumAlgorithm.setValue(omero.rtypes.rstring(ChecksumAlgorithmSHA1160.value));
			originalFile.setHasher(checksumAlgorithm);
			originalFile.setMimetype(omero.rtypes.rstring(datatype)); // or "application/octet-stream"
			//Now we save the originalFile object
			
			//Initialize the service to load the raw data
			RawFileStorePrx rawFileStore = mygateway.getRawFileService(ctx);
			long pos = 0;
			int rlen;
			byte[] buf = new byte[INC];
			ByteBuffer bbuf;
			//Open file and read stream
			try (FileInputStream stream = new FileInputStream(file)) {
			    rawFileStore.setFileId(originalFile.getId().getValue());
			    while ((rlen = stream.read(buf)) > 0) {
			        rawFileStore.write(buf, pos, rlen);
			        pos += rlen;
			        bbuf = ByteBuffer.wrap(buf);
			        bbuf.limit(rlen);
			    }
			    originalFile = rawFileStore.save();
			} catch (ServerError e) {
				// Auto-generated catch block
				e.printStackTrace();
			} catch (IOException e) {
				// Auto-generated catch block
				e.printStackTrace();
			} finally {
			   try {
				rawFileStore.close();
				} catch (ServerError e) {
					// Auto-generated catch block
					e.printStackTrace();
				}
			}
			
			fa.setFile(originalFile);
			fa.setDescription(omero.rtypes.rstring(description)); // The description set above e.g. PointsModel
			fa.setNs(omero.rtypes.rstring(NAME_SPACE_TO_SET)); // The name space you have set to identify the file annotation.
			fa = (FileAnnotation) dm.saveAndReturnObject(ctx, fa);
		} catch (DSOutOfServiceException | DSAccessException e1) {
			e1.printStackTrace();
		}
		return fa;
	}
	/**
     * @return the dataset id selected
     */
    public long getDatasetID() {
    	return dataChoice;
    }
    public long uploadImageToDataset(ImagePlus imp, Long did) {
    	List<Long> ids = new ArrayList<>(0);
		String title = imp.getTitle();
		String path = IJ.getDir("temp")+ title;
		IJ.saveAsTiff(imp, path);
		try {
			DatasetWrapper dataset = client.getDataset(1652l);
			ids = dataset.importImage(client, path);
			File f = new File(path);
			f.delete();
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
		return ids.get(0);
    }
    public long uploadImageToDataset(ImagePlus imp, String path, Long did) {
    	List<Long> ids = new ArrayList<>(0);
		try {
			if (client==null) {
				client=new Client(mygateway,ctx,new ExperimenterWrapper(session.getExperimenter()));
				//client = new Client();
			}
			DatasetWrapper dataset = client.getDataset(did);
			ids = dataset.importImage(client, path);
			File f = new File(path);
			f.delete();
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
		return ids.get(0);
    }
    
    protected Gateway getGateway() {
    	return mygateway;
    }
    protected SecurityContext getCTX() {
    	return ctx;
    }
}
