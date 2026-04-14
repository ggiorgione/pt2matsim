package org.matsim.pt2matsim.run;

import java.io.File; // import File for building absolute paths
import java.util.concurrent.ExecutionException; // required by PublicTransitMapper.run()

/**
 * MMUST scenario runner for mapping transit routes onto the OSM-derived network.
 * Run this from the workspace root to produce transitSchedule_mapped.xml and network_with_pt.xml.
 */
public class RunPublicTransitMapper {

	private static final String CONFIG_FILE = "scenarios/MMUST/tools/pt2matsim-tools/ptmapping_config.xml"; // PTMapper config with input/output paths

	public static void main(String[] args) throws InterruptedException, ExecutionException { // checked exceptions propagated from PublicTransitMapper
		String workingDir = System.getProperty("user.dir"); // get workspace root (must be workspace root when running)
		System.out.println("Working directory: " + workingDir); // print so user can verify the cwd is correct
		System.out.println("Config file: " + new File(workingDir, CONFIG_FILE).getAbsolutePath()); // print resolved config path

		PublicTransitMapper.run(CONFIG_FILE); // delegate to pt2matsim mapper with MMUST config
	}
}
