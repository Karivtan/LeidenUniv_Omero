package LeidenUniv.Omero;
import ij.io.DirectoryChooser;
import net.imagej.patcher.LegacyInjector;
import ij.IJ;
import ij.ImagePlus;
import java.io.File;
import java.util.ArrayList;
import org.scijava.command.Command;
import org.scijava.log.LogService;
import org.scijava.plugin.Parameter;
import org.scijava.plugin.Plugin;

@Plugin(type = Command.class, menuPath = "Plugins>LeidenUniv>OMERO>Convert Evos Tiffs")
public class ConvertEvosTiffs implements Command {
	
	static {
		LegacyInjector.preinit();
	}
	
	@Parameter
	private LogService log;

	public static void main(String[] args) {
		ConvertEvosTiffs cet = new ConvertEvosTiffs(); 
		cet.run();
	}
	public void run() {
		// TODO Auto-generated method stub
		DirectoryChooser dc = new DirectoryChooser("Select the folder that contains you Evos Tiffs, your folder can contain subfolders");
		ArrayList<String> Images = new ArrayList<String>();
		ArrayList<String> Dirs = new ArrayList<String>();
		if (dc.getDirectory()==null) {
			IJ.showMessage("No folder selected");
			return;
		} else {
			File f = new File(dc.getDirectory());
			System.out.println(dc.getDirectory());
			String [] files =f.list();
			Images= getTifs(Images, files, dc.getDirectory());
			Dirs=getSubDirs(Dirs,dc.getDirectory());
			if (Dirs.size()>0) {
				for (int i=0;i<Dirs.size();i++) {
					File DF = new File (Dirs.get(i));
					String [] subfiles = DF.list();
					Images=getTifs(Images,subfiles,Dirs.get(i)+"/");
				}
			}
		}
		//now we have all tif files with their directories so we can open and convert
		for (int i=0;i<Images.size();i++) {
			ImagePlus imp = IJ.openImage(Images.get(i));
			IJ.log("Resaving file " +(i+1) +" of " +Images.size());
			IJ.run(imp, "Save", "");
		}

	}
		
	static public ArrayList<String> getTifs(ArrayList<String> imgs, String [] fs, String dir){
		for (int i=0;i<fs.length;i++) {
			if (fs[i].toLowerCase().endsWith(".tif")||fs[i].toLowerCase().endsWith(".tiff")) {
				imgs.add(dir+fs[i]);
				System.out.println(dir+fs[i]);
			}
		}
		return imgs;
	}
	
	static public ArrayList<String> getSubDirs(ArrayList<String> Dirs, String dir){
		File f = new File(dir);
		String [] fs = f.list();
		for (String fn:fs) {
			// here we check whether we need to add it to the image list or the dirlist
			File f2= new File(dir+fn);
			if (f2.isDirectory()){
				Dirs.add(dir+fn);
				getSubDirs(Dirs,dir+fn+"/");
				System.out.println(dir+fn+"/");
			} 
		}
		return Dirs;
	}
}
