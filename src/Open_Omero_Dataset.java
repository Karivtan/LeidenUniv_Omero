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
import java.util.Collection;

import org.scijava.command.Command;
import org.scijava.plugin.Plugin;
import ij.plugin.PlugIn;
import net.imagej.omero.*;
import net.imglib2.type.numeric.RealType;
import omero.gateway.model.ImageData;

/**
 * This script uses ImageJ to open a complete dataset of images
 */
@Plugin(type = Command.class, menuPath = "Plugins>LeidenUniv>OMERO>Open OMERO Dataset")
public class Open_Omero_Dataset<T extends RealType<T>> extends OMEROCommand implements PlugIn{


	@Override
	/**
	 * runs the plugin and opens a selected dataset image set and displays them.
	 */
	public void run(String arg0) {
		OmeroConnectAndAttach.main(null);
	}

	@Override
	public void run() {
		OmeroConnectAndAttach.main(null);
	}
	
	public static void main (String []args) {
		@SuppressWarnings("rawtypes")
		Open_Omero_Dataset ood = new Open_Omero_Dataset();
		ood.run();
	}
}