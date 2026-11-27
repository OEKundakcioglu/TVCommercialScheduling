package scheduling.solver.heuristic.beecolony;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
class DecodedSchedule {

    private final int[][] commIdsPerInventory; // [invId] -> commercial ids in broadcast order
    private final double revenue;
    private final boolean attentionFeasible;
}
