package scheduling.solver.heuristic.beecolony;

import static com.google.common.collect.ImmutableList.toImmutableList;

import com.google.common.collect.ImmutableMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import scheduling.model.Commercial;
import scheduling.model.Inventory;
import scheduling.model.Problem;
import scheduling.model.enums.AttentionType;
import scheduling.solver.Solution;
import scheduling.solver.heuristic.beecolony.vrp.Vehicle;
import scheduling.solver.heuristic.beecolony.vrp.VrpProblem;
import scheduling.solver.heuristic.grasp.GraspSolution;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SolutionStringConverter {

    /// Builds the solution string of a constructed schedule, holding every commercial exactly once:
    ///
    /// [break 0] depot [break 1] depot ... [last break] depot [unscheduled, shuffled]
    ///
    /// Each break lists its scheduled commercials in sequence order, so the string decodes to
    /// exactly the constructed schedule.
    public static int[] toSolutionString(
            GraspSolution graspSolution, VrpProblem vrpProblem, Random random) {
        var assignedInvIds = graspSolution.getAssignedInvId();
        var depotId = vrpProblem.getDepot().id();

        var result = new ArrayList<Integer>();
        for (int[] sequence : graspSolution.getSequences()) {
            for (int commId : sequence) {
                result.add(commId);
            }
            result.add(depotId);
        }

        var unscheduledCommIds = new ArrayList<Integer>();
        for (int commId = 0; commId < assignedInvIds.length; commId++) {
            if (assignedInvIds[commId] == -1) {
                unscheduledCommIds.add(commId);
            }
        }
        Collections.shuffle(unscheduledCommIds, random);
        result.addAll(unscheduledCommIds);

        return result.stream().mapToInt(Integer::intValue).toArray();
    }

    public static Solution toSolution(BeeColonySolution beeSolution, VrpProblem vrpProblem) {
        var problem = vrpProblem.getProblem();
        var inventories = problem.getInventories();

        var decoded = decode(beeSolution.getSolutionString(), vrpProblem);
        if (!decoded.isAttentionFeasible()) {
            throw new IllegalStateException("Bee solution violates attention constraints");
        }

        var commIdsPerInventory = decoded.getCommIdsPerInventory();
        ImmutableMap.Builder<Inventory, List<Commercial>> builder = ImmutableMap.builder();
        for (int invId = 0; invId < inventories.length; invId++) {
            var commercials =
                    Arrays.stream(commIdsPerInventory[invId])
                            .mapToObj(problem::getCommercial)
                            .collect(toImmutableList());
            builder.put(inventories[invId], commercials);
        }

        return new Solution(builder.build(), decoded.getRevenue());
    }

    /// Decodes a solution string into the schedule it stands for, walking it left to right:
    ///
    /// - a depot closes the current break; the next break starts empty
    /// - a commercial joins the end of the current break when it fits there (slot cap, hourly
    ///   limit, group adjacency, break duration, suitability), otherwise it is skipped
    /// - everything after the depot that closes the last break is unscheduled
    static DecodedSchedule decode(int[] solutionString, VrpProblem vrpProblem) {
        var problem = vrpProblem.getProblem();
        var vehicles = vrpProblem.getVehicles();
        var distance = vrpProblem.getDistance();
        var depotId = vrpProblem.getDepot().id();

        var commIdsPerInventory = new int[vehicles.length][];
        Arrays.setAll(commIdsPerInventory, invId -> new int[0]);

        int vehicleIndex = 0;
        int lastNodeId = depotId;
        int time = 0;
        double revenue = 0.0;
        var hourUtilizations = new int[Arrays.stream(problem.getHours()).max().orElse(0) + 1];

        for (int nodeId : solutionString) {
            if (nodeId == depotId) {
                vehicleIndex++;
                if (vehicleIndex == vehicles.length) {
                    break;
                }
                lastNodeId = depotId;
                time = 0;
                continue;
            }

            var vehicle = vehicles[vehicleIndex];
            var vehicleId = vehicle.id();
            var hour = vehicle.hour();
            var serviceTime = vrpProblem.getCustomers()[nodeId].serviceTime();

            if (isExcluded(
                    problem,
                    distance,
                    vehicle,
                    lastNodeId,
                    nodeId,
                    time,
                    serviceTime,
                    hourUtilizations[hour],
                    commIdsPerInventory[vehicleId].length)) {
                continue;
            }

            revenue += problem.getRevenue(nodeId, vehicleId, time);
            commIdsPerInventory[vehicleId] = append(commIdsPerInventory[vehicleId], nodeId);
            time += serviceTime;
            hourUtilizations[hour] += serviceTime;
            lastNodeId = nodeId;
        }

        return new DecodedSchedule(
                commIdsPerInventory, revenue, isAttentionFeasible(problem, commIdsPerInventory));
    }

    private static boolean isExcluded(
            Problem problem,
            double[][][] distance,
            Vehicle vehicle,
            int lastNodeId,
            int nodeId,
            int time,
            int serviceTime,
            int hourUtilization,
            int commercialCount) {
        var vehicleId = vehicle.id();
        if (commercialCount >= problem.getInventory(vehicleId).getMaxCommercialCount()) {
            return true;
        }
        if (hourUtilization + serviceTime > Problem.HOURLY_BROADCAST_LIMIT) {
            return true;
        }
        if (Double.isInfinite(distance[vehicleId][lastNodeId][nodeId])) {
            return true;
        }
        if (time + serviceTime > vehicle.timeLimit()) {
            return true;
        }
        if (!problem.isSuitable(nodeId, vehicleId)) {
            return true;
        }
        return false;
    }

    private static int[] append(int[] values, int value) {
        var result = Arrays.copyOf(values, values.length + 1);
        result[values.length] = value;
        return result;
    }

    private static boolean isAttentionFeasible(Problem problem, int[][] commIdsPerInventory) {
        for (int invId = 0; invId < commIdsPerInventory.length; invId++) {
            var sequence = commIdsPerInventory[invId];
            var sequenceLength = sequence.length;
            for (int position = 0; position < sequenceLength; position++) {
                if (!AttentionType.anySatisfied(
                        problem.getAttentionTypes(sequence[position], invId),
                        position,
                        sequenceLength)) {
                    return false;
                }
            }
        }
        return true;
    }
}
