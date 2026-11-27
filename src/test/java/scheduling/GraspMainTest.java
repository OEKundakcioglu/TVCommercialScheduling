package scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

class GraspMainTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @TempDir Path tempDir;

    @Test
    void localSearchFalseRecordsNoNeighborhoodsAndNoLocalSearchWork() throws Exception {
        var exitCode =
                new CommandLine(new GraspMain())
                        .execute(
                                "--instance",
                                "src/test/resources/end-to-end-test.json",
                                "--output",
                                tempDir.toString(),
                                "--timeLimit",
                                "1",
                                "--localSearch",
                                "false");

        assertEquals(0, exitCode);
        try (var runDirs = Files.list(tempDir.resolve("end-to-end-test"))) {
            var solutionPath = runDirs.findFirst().orElseThrow().resolve("solution.json");
            var information = MAPPER.readTree(solutionPath.toFile()).get("additionalInformation");
            assertTrue(information.at("/config/vndConfig/neighborhoods").isEmpty());
            assertEquals(0, information.at("/searchStatistics/totalIterations").asInt());
            assertEquals(0.0, information.at("/localSearchStatistics/totalRevenueGain").asDouble());
        }
    }
}
