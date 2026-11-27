package scheduling.solver.heuristic.beecolony;

import lombok.RequiredArgsConstructor;
import scheduling.solver.heuristic.beecolony.vrp.VrpProblem;

@RequiredArgsConstructor
public class FitnessEvaluator {

    private static final double INVALID_FITNESS = 1e-9;

    private final VrpProblem vrpProblem;

    /// Returns the revenue of the schedule the string decodes to, or a near-zero fitness when that
    /// schedule violates the attention rules.
    public double evaluate(int[] solutionString) {
        var decoded = SolutionStringConverter.decode(solutionString, vrpProblem);
        if (!decoded.isAttentionFeasible()) {
            return INVALID_FITNESS;
        }
        return decoded.getRevenue();
    }
}
