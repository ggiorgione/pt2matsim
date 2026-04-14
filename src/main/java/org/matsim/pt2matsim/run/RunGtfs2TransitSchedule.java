package org.matsim.pt2matsim.run;

import java.io.File; // import File for building absolute paths

/**
 * MMUST scenario runner for GTFS to MATSim transit schedule conversion.
 * Run this from the workspace root to produce transitSchedule_unmapped.xml and transitVehicles.xml.
 */
public class RunGtfs2TransitSchedule {

	private static final String GTFS_FOLDER = "scenarios/MMUST/tools/VISUM/GTFS/042026"; // path to GTFS folder relative to workspace root
	private static final String SAMPLE_DAY = "dayWithMostTrips"; // select the day with the most trips for best coverage
	private static final String OUTPUT_CRS = "EPSG:3857"; // Web Mercator CRS, consistent with network and PTMapper
	private static final String OUTPUT_SCHEDULE = "scenarios/MMUST/tools/OSM/pt2matsim-tools/output/transitSchedule_unmapped.xml"; // unmapped schedule output path
	private static final String OUTPUT_VEHICLES = "scenarios/MMUST/tools/OSM/pt2matsim-tools/output/transitVehicles.xml"; // vehicle definitions output path

	public static void main(String[] args) {
		String workingDir = System.getProperty("user.dir"); // get workspace root (must be workspace root when running)
		System.out.println("Working directory: " + workingDir); // print so user can verify the cwd is correct
		System.out.println("GTFS folder: " + new File(workingDir, GTFS_FOLDER).getAbsolutePath()); // print resolved GTFS path
		System.out.println("Output schedule: " + new File(workingDir, OUTPUT_SCHEDULE).getAbsolutePath()); // print resolved output path

		Gtfs2TransitSchedule.run( // call the pt2matsim converter with MMUST-specific paths
				GTFS_FOLDER, // GTFS input folder
				SAMPLE_DAY, // sample day selection strategy
				OUTPUT_CRS, // output coordinate system
				OUTPUT_SCHEDULE, // output schedule file
				OUTPUT_VEHICLES, // output vehicles file
				null, // no additional line info file needed
				false // do not write CRS attribute into schedule
		);
	}
}
