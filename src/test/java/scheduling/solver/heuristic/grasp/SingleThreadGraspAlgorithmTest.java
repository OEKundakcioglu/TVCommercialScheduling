package scheduling.solver.heuristic.grasp;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import scheduling.model.Commercial;
import scheduling.model.Inventory;
import scheduling.model.Problem;
import scheduling.model.enums.AttentionType;
import scheduling.model.enums.PricingType;
import scheduling.solver.FeasibilityCheck;
import scheduling.solver.RunInfo;
import scheduling.solver.heuristic.grasp.vnd.VNDConfig;
import scheduling.solver.heuristic.grasp.vnd.neighborhood.InsertNeighborhood;
import scheduling.solver.heuristic.grasp.vnd.neighborhood.Neighborhood;
import scheduling.solver.heuristic.grasp.vnd.selector.SequentialSelector;
import scheduling.solver.heuristic.grasp.vnd.strategy.FirstImprovingStrategy;

class SingleThreadGraspAlgorithmTest {

    private static final Commercial[] COMMERCIALS =
            new Commercial[] {
                new Commercial(0, 0, 0, 30, 10.0, PricingType.FIXED),
                new Commercial(1, 1, 0, 30, 15.0, PricingType.FIXED),
            };

    private Problem buildSmallProblem() {
        var revenueMatrix = new double[2][1][120];
        for (int c = 0; c < 2; c++) {
            for (int t = 0; t < 120; t++) {
                revenueMatrix[c][0][t] = COMMERCIALS[c].getPrice();
            }
        }
        var ratings = new double[1][2][1];
        ratings[0][0][0] = 1.0;
        ratings[0][1][0] = 1.0;
        return new Problem(
                COMMERCIALS,
                new Inventory[] {new Inventory(0, 120, 1, 4)},
                new int[] {1},
                new boolean[][] {{true}, {true}},
                new AttentionType[][][] {{{AttentionType.N}}, {{AttentionType.N}}},
                new int[][] {{0}, {0}},
                new int[][] {{0, 1}},
                ratings,
                revenueMatrix);
    }

    private GraspConfig buildConfig(Problem problem) {
        return buildConfig(List.of(new InsertNeighborhood(problem)), 5);
    }

    private GraspConfig buildConfig(List<Neighborhood> neighborhoods, int elitePoolSize) {
        var vndConfig =
                new VNDConfig(
                        new FirstImprovingStrategy(), neighborhoods, new SequentialSelector(), 0.0);
        return new GraspConfig(
                new RunInfo("test", 0), 1, elitePoolSize, vndConfig, 0.99, 1.01, 100);
    }

    @Test
    void run_returnsSolverSolutionWithNonNullSolutionAndNonNegativeRevenue() {
        var problem = buildSmallProblem();
        var config = buildConfig(problem);
        var algorithm = new SingleThreadGraspAlgorithm(config, new Random(42));

        var result = algorithm.run(problem);

        assertNotNull(result);
        assertNotNull(result.getBestSolution());
        assertTrue(result.getBestSolution().getTotalRevenue() >= 0.0);
    }

    @Test
    void run_returnsNonEmptyCheckpoints() {
        var problem = buildSmallProblem();
        var config = buildConfig(problem);
        var algorithm = new SingleThreadGraspAlgorithm(config, new Random(42));

        var result = algorithm.run(problem);

        assertNotNull(result.getCheckPoints());
        assertFalse(result.getCheckPoints().isEmpty());
    }

    @Test
    void run_returnsNonNullGraspInformationWithAllStatistics() {
        var problem = buildSmallProblem();
        var config = buildConfig(problem);
        var algorithm = new SingleThreadGraspAlgorithm(config, new Random(42));

        var result = algorithm.run(problem);

        var info = result.getAdditionalInformation();
        assertNotNull(info);
        assertNotNull(info.getSearchStatistics());
        assertNotNull(info.getConstructionStatistics());
        assertNotNull(info.getLocalSearchStatistics());
        assertNotNull(info.getPathRelinkingStatistics());
    }

    @Test
    void run_withoutNeighborhoods_skipsLocalSearchAndReturnsFeasibleSolution() {
        var problem = buildSmallProblem();
        var config = buildConfig(List.of(), 5);
        var algorithm = new SingleThreadGraspAlgorithm(config, new Random(42));

        var result = algorithm.run(problem);

        var info = result.getAdditionalInformation();
        assertEquals(0, info.getSearchStatistics().getTotalIterations());
        assertEquals(0.0, info.getLocalSearchStatistics().getTotalRevenueGain());
        assertTrue(info.getConstructionStatistics().getCallCount() > 0);
        assertFalse(result.getCheckPoints().isEmpty());
        assertDoesNotThrow(() -> FeasibilityCheck.check(problem, result.getBestSolution()));
    }

    @Test
    void run_withElitePoolSizeOne_neverRelinks() {
        var problem = buildSmallProblem();
        var config = buildConfig(List.of(new InsertNeighborhood(problem)), 1);
        var algorithm = new SingleThreadGraspAlgorithm(config, new Random(42));

        var result = algorithm.run(problem);

        var info = result.getAdditionalInformation();
        assertEquals(0, info.getPathRelinkingStatistics().getCallCount());
        assertTrue(info.getLocalSearchStatistics().getCallCount() > 0);
    }
}
