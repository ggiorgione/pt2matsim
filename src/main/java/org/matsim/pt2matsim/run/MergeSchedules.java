package org.matsim.pt2matsim.run;

import org.matsim.pt.transitSchedule.api.TransitSchedule;
import org.matsim.pt2matsim.tools.ScheduleTools;
import org.matsim.vehicles.Vehicle;
import org.matsim.vehicles.VehicleType;
import org.matsim.vehicles.VehicleUtils;
import org.matsim.vehicles.Vehicles;

/**
 * Merges multiple unmapped transit schedules and vehicle files into one combined output.
 * Usage: MergeSchedules <outputSchedule> <outputVehicles> <schedule1> <vehicles1> [<schedule2> <vehicles2> ...]
 */
public final class MergeSchedules {

	private MergeSchedules() {} // prevent instantiation since all methods are static

	/**
	 * Entry point: reads schedule+vehicle pairs and merges all into one file.
	 */
	public static void main(String[] args) {
		if (args.length < 4 || args.length % 2 != 0) { // need at least output pair + one input pair, all even count
			throw new IllegalArgumentException(
				"Usage: MergeSchedules <outputSchedule> <outputVehicles> <schedule1> <vehicles1> [<schedule2> <vehicles2> ...]");
		}

		String outputSchedule = args[0]; // output schedule file path
		String outputVehicles = args[1]; // output vehicles file path

		TransitSchedule baseSchedule = ScheduleTools.createSchedule(); // create empty base schedule to merge into
		Vehicles baseVehicles = VehicleUtils.createVehiclesContainer(); // create empty vehicles container to fill

		for (int i = 2; i < args.length; i += 2) { // iterate over input pairs, step 2 each time
			String scheduleFile = args[i]; // current schedule file path
			String vehiclesFile = args[i + 1]; // current vehicles file path

			System.out.println("[MergeSchedules] Merging schedule: " + scheduleFile); // log what we're processing
			TransitSchedule mergeSchedule = ScheduleTools.readTransitSchedule(scheduleFile); // read schedule from disk
			ScheduleTools.mergeSchedules(baseSchedule, mergeSchedule); // merge this schedule into the base

			System.out.println("[MergeSchedules] Merging vehicles: " + vehiclesFile); // log vehicles step
			Vehicles mergeVehicles = ScheduleTools.readVehicles(vehiclesFile); // read vehicles from disk
			mergeVehiclesInto(baseVehicles, mergeVehicles); // merge vehicles into the base container
		}

		ScheduleTools.writeTransitSchedule(baseSchedule, outputSchedule); // write the merged schedule to disk
		ScheduleTools.writeVehicles(baseVehicles, outputVehicles); // write the merged vehicles to disk
		System.out.println("[MergeSchedules] Done. Merged schedule written to: " + outputSchedule); // done
	}

	/**
	 * Adds all vehicle types and vehicles from merge into base, skipping any duplicate IDs.
	 */
	private static void mergeVehiclesInto(Vehicles base, Vehicles merge) {
		for (VehicleType vt : merge.getVehicleTypes().values()) { // iterate every vehicle type in the merge set
			if (!base.getVehicleTypes().containsKey(vt.getId())) { // skip if this type ID already exists in base
				base.addVehicleType(vt); // add the vehicle type to base container
			}
		}
		for (Vehicle v : merge.getVehicles().values()) { // iterate every vehicle instance in the merge set
			if (!base.getVehicles().containsKey(v.getId())) { // skip if this vehicle ID already exists in base
				base.addVehicle(v); // add the vehicle instance to base container
			}
		}
	}
}
