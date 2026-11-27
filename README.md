# TV commercial scheduling

This repository holds the code, the instances and the experiment results for the paper
"Television Commercial Scheduling with Industry-Specific Constraints and Audience-Based Ratings".

## What is here

- **GRASP**: the algorithm proposed in the paper, a GRASP with adaptive variable neighbourhood
  descent and path relinking. It runs on one thread (S-GRASP) or on several (P-GRASP).
- **Bee colony**: the benchmark, a hybrid artificial bee colony algorithm adapted from Yu et al.
  (2019), who proposed it for the team orienteering problem with time windows and time-dependent
  scores.
- **MIP**: the mixed-integer programming model of the problem, solved with Gurobi.
- `json_files/`: the 100 instances used in the paper.
- `output/`: the results reported in the paper.

## Requirements

- JDK 25. The Gradle wrapper is included.
- Gurobi 13 and a Gurobi licence, only for the MIP. GRASP and the bee colony algorithm do not need
  it.

## Running

Build and test:

```
./gradlew clean build
```

GRASP, single thread and 31 threads, 300 seconds:

```
./gradlew runGrasp --args="-i json_files/1.json -o runs/grasp_single -t 300 -s 0"
./gradlew runGrasp --args="-i json_files/1.json -o runs/grasp_parallel -t 300 -s 0 --threads 31"
```

Bee colony:

```
./gradlew runBeeColony --args="-i json_files/1.json -o runs/bee_colony -s 0 -t 300 --populationSize 1000 --initialTemperature 0.002 --coolingCoefficient 0.98 --coolingInterval 50"
```

MIP, two hours:

```
./gradlew runMip --args="-i json_files/1.json -o runs/mip -t 7200"
```

Each run writes a `solution.json` and a `console.log` under the output folder. Every entry point
lists its options with `--help`, for example `./gradlew runGrasp --args="--help"`.

## Results

Each folder under `output/` holds one experiment, with one subfolder per instance and one per run.

| Folder | Content |
| --- | --- |
| `grasp_single` | S-GRASP, six configurations, three seeds |
| `grasp_parallel` | P-GRASP with 31 threads, six configurations, three seeds |
| `ablation_no_path_relinking`, `ablation_no_local_search`, `ablation_construction_only` | GRASP with components switched off |
| `bee_colony` | Bee colony, two configurations, three seeds |
| `bee_colony_tuning` | Bee colony parameter tuning on 20 instances |
| `mip` | MIP with a two-hour limit |
| `bound_model` | The upper bounds used in the paper. The model that computes them is not part of this code. |

## License

The code is released under the MIT License, see `LICENSE`. The instances in `json_files/` and
the results in `output/` are released under CC BY 4.0, see `LICENSE-DATA`. If you use them,
please cite the paper.

## Reference

V. F. Yu, P. Jewpanya, S.-W. Lin, and A. A. N. P. Redi. Team orienteering problem with time
windows and time-dependent scores. Computers & Industrial Engineering, 127:213–224, 2019.
https://doi.org/10.1016/j.cie.2018.11.044
