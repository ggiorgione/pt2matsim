package org.matsim.pt2matsim.run;

import org.matsim.api.core.v01.Id;
import org.matsim.api.core.v01.network.Link;
import org.matsim.api.core.v01.network.Network;
import org.matsim.pt.transitSchedule.api.MinimalTransferTimes;
import org.matsim.pt.transitSchedule.api.TransitLine;
import org.matsim.pt.transitSchedule.api.TransitRoute;
import org.matsim.pt.transitSchedule.api.TransitRouteStop;
import org.matsim.pt.transitSchedule.api.TransitSchedule;
import org.matsim.pt.transitSchedule.api.TransitStopFacility;
import org.matsim.pt2matsim.tools.NetworkTools;
import org.matsim.pt2matsim.tools.ScheduleTools;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Removes transit routes that contain stops referencing loop links (isolated self-loop links
 * created by pt2matsim PTMapper when a stop could not be mapped to any real network link).
 * These routes cause MATSim to crash at startup with "No route found" in UmlaufInterpolator.
 * Usage: RemoveLoopLinkRoutes <networkFile> <scheduleFile> <outputScheduleFile>
 */
public final class RemoveLoopLinkRoutes {

	private RemoveLoopLinkRoutes() {} // prevent instantiation since all methods are static

	/**
	 * Entry point: loads network + schedule, removes problematic routes, writes cleaned schedule.
	 */
	public static void main(String[] args) {
		if (args.length != 3) { // need exactly 3 arguments
			throw new IllegalArgumentException("Usage: RemoveLoopLinkRoutes <networkFile> <scheduleFile> <outputScheduleFile>");
		}

		String networkFile = args[0]; // input network (to look up link endpoints)
		String scheduleFile = args[1]; // input mapped transit schedule
		String outputFile = args[2]; // output cleaned schedule

		System.out.println("[RemoveLoopLinkRoutes] Reading network: " + networkFile); // log step
		Network network = NetworkTools.readNetwork(networkFile); // load network so we can look up link nodes

		System.out.println("[RemoveLoopLinkRoutes] Reading schedule: " + scheduleFile); // log step
		TransitSchedule schedule = ScheduleTools.readTransitSchedule(scheduleFile); // load mapped schedule

		int removedRoutes = 0; // count of removed routes for reporting
		int removedLines  = 0; // count of removed lines (those that become empty) for reporting

		for (TransitLine line : new ArrayList<>(schedule.getTransitLines().values())) { // copy to list so we can modify schedule while iterating
			for (TransitRoute route : new ArrayList<>(line.getRoutes().values())) { // copy route list for same reason
				if (hasLoopLinkStop(route, network)) { // check if this route uses any loop-link stop
					line.removeRoute(route); // remove the problematic route from its line
					removedRoutes++; // increment counter
				}
			}
			if (line.getRoutes().isEmpty()) { // if all routes were removed the line is now empty
				schedule.removeTransitLine(line); // remove the empty line from the schedule
				removedLines++; // increment counter
			}
		}

		System.out.println("[RemoveLoopLinkRoutes] Removed " + removedRoutes + " routes and " + removedLines + " empty lines."); // report

		// collect all stop facilities still referenced by surviving routes
		Set<Id<TransitStopFacility>> usedStopIds = new HashSet<>(); // will hold IDs of stops still in use
		for (TransitLine line : schedule.getTransitLines().values()) { // iterate remaining lines
			for (TransitRoute route : line.getRoutes().values()) { // iterate remaining routes
				for (TransitRouteStop stop : route.getStops()) { // iterate each stop in the route
					usedStopIds.add(stop.getStopFacility().getId()); // mark this stop as in use
				}
			}
		}

		// remove stop facilities not referenced by any surviving route — these cause SwissRailRaptorData NPE
		int removedStops = 0; // count of removed stop facilities
		for (TransitStopFacility facility : new ArrayList<>(schedule.getFacilities().values())) { // copy to list before modifying
			if (!usedStopIds.contains(facility.getId())) { // stop is orphaned — no route uses it anymore
				schedule.removeStopFacility(facility); // remove orphaned stop so RAPTOR doesn't find it via QuadTree
				removedStops++; // increment counter
			}
		}
		System.out.println("[RemoveLoopLinkRoutes] Removed " + removedStops + " orphaned stop facilities."); // report

		// remove MinimalTransferTimes entries that reference deleted stop IDs —
		// otherwise SwissRailRaptorData.getFacilities().get(id) returns null → null key in map → NPE
		MinimalTransferTimes mtt = schedule.getMinimalTransferTimes(); // get the transfer times table from the schedule
		MinimalTransferTimes.MinimalTransferTimesIterator mttIter = mtt.iterator(); // iterator over all (from, to) pairs
		List<Id<TransitStopFacility>[]> toRemoveMtt = new ArrayList<>(); // collect pairs to remove (can't remove while iterating)
		while (mttIter.hasNext()) { // scan every entry in the transfer table
			mttIter.next(); // advance to next entry
			Id<TransitStopFacility> from = mttIter.getFromStopId(); // get from-stop ID of this entry
			Id<TransitStopFacility> to   = mttIter.getToStopId();   // get to-stop ID of this entry
			if (!usedStopIds.contains(from) || !usedStopIds.contains(to)) { // at least one stop was deleted
				@SuppressWarnings("unchecked")
				Id<TransitStopFacility>[] pair = new Id[]{from, to}; // store pair for deferred removal
				toRemoveMtt.add(pair); // queue for removal
			}
		}
		for (Id<TransitStopFacility>[] pair : toRemoveMtt) { // now actually remove each stale entry
			mtt.remove(pair[0], pair[1]); // remove this (from, to) pair from the transfer times table
		}
		System.out.println("[RemoveLoopLinkRoutes] Removed " + toRemoveMtt.size() + " stale MinimalTransferTimes entries."); // report

		ScheduleTools.writeTransitSchedule(schedule, outputFile); // write the cleaned schedule to disk
		System.out.println("[RemoveLoopLinkRoutes] Done. Written to: " + outputFile); // done
	}

	/**
	 * Returns true if any stop in the route references a loop link.
	 * A loop link is a self-loop (fromNode == toNode) created by pt2matsim for unmapped stops.
	 */
	private static boolean hasLoopLinkStop(TransitRoute route, Network network) {
		for (TransitRouteStop stop : route.getStops()) { // check every stop in this route
			Id<Link> linkId = stop.getStopFacility().getLinkId(); // get the stop's referenced link
			if (linkId == null) { // stop has no link reference at all — unmapped
				return true; // treat as problematic
			}
			Link link = network.getLinks().get(linkId); // look up the link in the network
			if (link == null) { // link referenced by stop doesn't exist in network
				return true; // treat as problematic
			}
			if (link.getFromNode().getId().equals(link.getToNode().getId())) { // self-loop = loop link
				return true; // this is an isolated dummy link, can't be routed through
			}
		}
		return false; // all stops reference real connected links
	}
}
