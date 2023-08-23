/*
 *------------------------------------------------------------------------------
 *  Copyright (C) 2017 University of Dundee & Open Microscopy Environment.
 *  All rights reserved.
 *  
 *  Adapted by Joost Willemse to return an ImagePlus ArrayList
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation; either version 2 of the License, or
 *  (at your option) any later version.
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License along
 *  with this program; if not, write to the Free Software Foundation, Inc.,
 *  51 Franklin Street, Fifth Floor, Boston, MA 02110-1301 USA.
 *
 *------------------------------------------------------------------------------
 */
package LeidenUniv.Omero;
import ij.IJ;
import omero.gateway.Gateway;
import omero.gateway.SecurityContext;
import omero.gateway.facility.BrowseFacility;
import omero.gateway.model.ImageData;
import omero.model.IObject;


/**
 * This script uses ImageJ to Subtract Background
 * The purpose of the script is to be used in the Scripting Dialog
 * of Fiji (File > New > Script).
 */
public class getOmeroIDs {
	// Edit value
	private BrowseFacility browser;
	private SecurityContext ctx;
	private Gateway gateway = null;
	
    protected void archiveImagePlus(Long imageId, ImageData data, Long gid)
    {
       //TODO add archiving tags to selected images.
    }
    
    protected void selectDatasetForArchiving()
        {
           //TODO add archiving tags to selected images.
        }
 	
 	public void checkImageInfo(ImageData data, Gateway gw) throws Exception{
 		ImageData id = browser.getImage(ctx, data.getId());
 		IJ.log(""+id.getFilesetId()); // this contains data
 		//IJ.log(id.getReference().toString()); //still null
 		
 		omero.model.Image i1 = id.asImage();
 		IJ.log(""+i1.isLoaded()); // image is loaded
 		omero.model.Fileset f2 =i1.getFileset();
 		IObject f1 =browser.findIObject(ctx, "Fileset.class", f2.getId().getValue(),true);
 		IJ.log(""+f1.isLoaded()); //is not loaded
 		IJ.log(""+i1.getFileset().getPrimaryFilesetEntry().getClientPath().toString());
 		
 		//DataObject fs = browser.findObject(ctx, DataObject.class, id.getFilesetId()); // does not work with filesetid
 		//FileData fs2 = (FileData)fs;
 		//IJ.log(""+fs2.getAbsolutePath()); // also returns null // still null
 		//OriginalFile of = new OriginalFile(data.getId(), true);
 		//Set s1 = data.getAnnotations(); // only gets null
 		//IJ.log(""+s1.size());
 		
 		//IJ.log("doing this");
 		//IJ.log(of.getPath()); // is empty
 		
 		/*if (data.getAcquisitionDate()!=null) {
			 IJ.log(data.getAcquisitionDate().toString());
			 IJ.log(data.getParentFilePath());
			 IJ.log(data.getPathToFile()); // returns null
			 IJ.log(data.getReference().toString());
		 } else {
			 IJ.log("option 2");
			 IJ.log(data.getCreated().toString());
			 IJ.log("PFP");
			 IJ.log(data.getParentFilePath()); // empty
			 IJ.log("FP");
			 IJ.log(data.getPathToFile()); //empty
			 IJ.log("name");
			 IJ.log(data.getName());
			 IJ.log("desc"); //blank string
			 IJ.log(data.getDescription()); 
			 IJ.log("format"); 
			 IJ.log(data.getFormat());
			 
			 // gives null pointer so dive deeper, change to asimage and get more info
			 //IJ.log(data.getReference().toString());
			 /*ome.model.core.Image im = data.asImage();
			 ome.model.fs.Fileset fs = im.getFileset()i
			 fs.addImage(im);
			 omero.model.FilesetEntry fse =fs.getPrimaryFilesetEntry();
			 
			 if (fse!=null) {
				 IJ.log(fse.getClientPath().getValue());
			 }*/
 	//conclusion, cannot get file, so we need exporters
 		/*try{
	 		OMEROLocation ol = new OMEROLocation(HOST,PORT,Username,Password); // causing conflict issues with omero update site and the downloadable jar from omero
			
			Context context = new Context(DefaultOMEROService.class);
			OMEROService dos = context.service(OMEROService.class); // also not found
			OMEROSession os = dos.createSession(ol);// Here we create a new session, but one should still exist based on the gateway connection previously made
			//OMEROSession os = dos.session();
			client cl = os.getClient();
			
 			ServiceFactoryPrx sf = cl.getSession();
 	 		omero.api.ExporterPrx exp = sf.createExporter();
 			exp.addImage(data.getId());
 			long length = exp.generateTiff();
 			long read=0;
 			byte [] buf;
 			String temp = "f:/Temp/test.tif";
 			File f = new File(temp);
 			FileOutputStream output = new FileOutputStream(temp, true);
 			while (true) {
 				buf= exp.read(read,1000000);
 				output.write(buf);
 				if (buf.length<1000000) {
 					break;
 				}
 				read +=buf.length;
 			}
 			output.close();
 		}catch (Exception e) {
 			IJ.log(e.toString());
	       	 IJ.log(e.getLocalizedMessage());
	       	 IJ.log(e.getMessage());
	       	 StackTraceElement[] t = e.getStackTrace();
        	for (int i=0;i<t.length;i++){
        		IJ.log(t[i].toString());
        	}
 		} finally {

 		}
 		*/
 		
 	}
 	

// used for testing when running the plugin stand alone
    public static void main(String[] args) {
    	getOmeroIDs om = new getOmeroIDs();
    	om.selectDatasetForArchiving();
    }
}