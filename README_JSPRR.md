# JSPRR - Joint Service Placement with Randomized Rounding

A service placement optimization project built on **iFogSim2** that uses Integer Linear Programming (ILP) and Randomized Rounding to optimally place service modules across fog computing infrastructure including base stations and cloud resources.

## Overview

This project implements an intelligent service placement algorithm for fog computing environments. It solves the problem of distributing service modules across heterogeneous computing resources (base stations and cloud) while optimizing for resource utilization and minimizing cloud usage penalties.

### Key Features

- **ILP-based Optimization**: Uses Linear Programming relaxation for optimal service placement
- **Randomized Rounding**: Converts fractional LP solutions to feasible integer solutions
- **Multi-Resource Constraints**: Considers storage, compute, RAM, uplink, and downlink bandwidth
- **Cloud Penalty Model**: Prioritizes edge placement over cloud to reduce latency
- **Network Topology Awareness**: Incorporates link latency and bandwidth in routing decisions
- **CSV-Based Configuration**: Easy setup through CSV files for devices, services, and topology

## Project Structure

```
org/example/jsprr/
├── BaseStationDevice.java      # Base station/edge device model
├── CloudDevice.java             # Cloud resource model (extends BaseStationDevice)
├── ServiceModule.java           # Service module with resource requirements
├── NetworkTopology.java         # Network graph with latency and bandwidth
├── Link.java                    # Network link representation
├── CommDemand.java              # Communication requirements between services
├── ILPFormulation.java          # Linear programming formulation
├── RandomizedRounding.java      # LP solution rounding algorithm
├── PlacementManager.java        # Placement orchestration logic
├── PlacementResult.java         # Placement solution container
├── RoutingManager.java          # Network routing logic
└── MainJSPRRSimulation.java    # Main simulation entry point
```

## Algorithm

### 1. ILP Formulation
The placement problem is formulated as:

**Minimize:**
```
Σ Σ cost(s,b) * x(s,b)
```

**Subject to:**
- Each service assigned to exactly one base station: `Σ x(s,b) = 1`
- Storage constraints: `Σ storage(s) * x(s,b) ≤ capacity(b)`
- Compute constraints: `Σ compute(s) * x(s,b) ≤ capacity(b)`
- Bandwidth constraints: `Σ bandwidth(s) * x(s,b) ≤ capacity(b)`

Where `x(s,b)` ∈ [0,1] represents the assignment of service `s` to base station `b`.

### 2. Randomized Rounding
Converts fractional LP solution to integer solution:
- For each service, probabilistically select base station based on LP values
- Ensures exactly one assignment per service
- Respects resource constraints through capacity checks

## Input Files

### 1. `base_stations.csv`
Defines the computing infrastructure:
```csv
id,storage,compute,ram,bw,isCloud,cloudLatency
BS1,1000,100,32,500,false,0
BS2,800,80,16,400,false,0
CLOUD,10000,1000,128,2000,true,50
```

**Columns:**
- `id`: Unique identifier
- `storage`: Storage capacity (GB)
- `compute`: Compute capacity (MIPS)
- `ram`: RAM capacity (GB)
- `bw`: Bandwidth capacity (Mbps)
- `isCloud`: true for cloud resources
- `cloudLatency`: Latency to cloud (ms)

### 2. `network_topology.csv`
Defines network links between devices:
```csv
from,to,latency,bandwidth
BS1,BS2,10,1000
BS1,CLOUD,50,500
BS2,CLOUD,50,500
```

**Columns:**
- `from`: Source device ID
- `to`: Destination device ID
- `latency`: Link latency (ms)
- `bandwidth`: Link bandwidth (Mbps)

### 3. `services.csv`
Defines service modules to be placed:
```csv
id,storage,compute,ram,uplink,downlink
SVC1,100,10,4,50,50
SVC2,200,20,8,100,100
SVC3,150,15,6,75,75
```

**Columns:**
- `id`: Service identifier
- `storage`: Required storage (GB)
- `compute`: Required compute (MIPS)
- `ram`: Required RAM (GB)
- `uplink`: Uplink bandwidth requirement (Mbps)
- `downlink`: Downlink bandwidth requirement (Mbps)

### 4. `communication_demands.csv`
Defines communication between services:
```csv
from,to,demand
SVC1,SVC2,100
SVC2,SVC3,150
```

**Columns:**
- `from`: Source service ID
- `to`: Destination service ID
- `demand`: Traffic volume (Mbps)

## Installation & Setup

### Prerequisites
- **Java**: JDK 8 or higher
- **iFogSim2**: Base framework
- **Apache Commons Math3**: For linear programming solver

### Dependencies
The project requires the following JARs (included in iFogSim2):
- `cloudsim-*.jar`
- `commons-math3-*.jar`
- `guava-*.jar`
- `json-simple-*.jar`

### Setup in IntelliJ IDEA
1. Clone or open the iFogSim2 project
2. Verify JARs in the `JARs` folder are added as libraries
3. Navigate to `src/org/example/jsprr/`
4. Create the required CSV input files in the project root
5. Run `MainJSPRRSimulation.java`

### Setup in Eclipse
1. Import iFogSim2 as existing Java project
2. Add JARs from `JARs` folder to build path
3. Create CSV input files in project directory
4. Run `MainJSPRRSimulation` class

## Running the Simulation

1. **Prepare Input Files**: Create the four CSV files described above
2. **Run Main Class**: Execute `MainJSPRRSimulation.java`
3. **View Output**: Check console for placement results and statistics

### Expected Output
```
📡 Loading base stations...
   Loaded 3 devices (2 base stations, 1 cloud)
🌐 Loading network topology...
   Loaded 3 links
📦 Loading services...
   Loaded 5 service modules
💬 Loading communication demands...
   Loaded 8 demands

🧮 Solving ILP for optimal placement...
   LP solved in 45ms

🎲 Applying randomized rounding...
   ✅ Valid placement found

📊 Placement Results:
   SVC1 → BS1
   SVC2 → BS1
   SVC3 → BS2
   SVC4 → BS2
   SVC5 → CLOUD

📈 Summary:
   Services on Edge: 4
   Services on Cloud: 1
   Total Cost: 12.45
```

## Cost Model

The placement cost considers:
- **Resource Utilization**: Normalized by device capacity
- **Cloud Penalty**: 5.0× penalty for cloud placement (encourages edge placement)
- **Communication Cost**: Based on inter-service traffic and network latency

## Key Classes

### `ILPFormulation`
- Formulates the placement problem as Linear Programming
- Uses Apache Commons Math3 SimplexSolver
- Returns fractional solution matrix `x[s][b]`

### `RandomizedRounding`
- Converts LP solution to integer placement
- Probabilistic selection based on LP values
- Validates capacity constraints

### `PlacementManager`
- Orchestrates the placement workflow
- Coordinates ILP solving and rounding
- Validates and returns final placement

### `RoutingManager`
- Computes shortest paths using Dijkstra's algorithm
- Calculates routing costs for service communication
- Considers both latency and bandwidth

## Customization

### Modify Optimization Objective
Edit `ILPFormulation.java` to change cost calculation:
```java
double cost = (svc.getStorageReq() / base.getStorageCapacity())
            + (svc.getComputeReq() / base.getComputeCapacity())
            + customPenalty;
```

### Adjust Cloud Penalty
In `ILPFormulation.java`:
```java
double penalty = base instanceof CloudDevice ? 5.0 : 0.0;
```

### Change Rounding Strategy
Modify `RandomizedRounding.java` for deterministic or greedy rounding.

## Limitations

- **Scale**: Suitable for small to medium problem sizes (< 100 services, < 50 devices)
- **LP Relaxation**: May not always find optimal integer solution
- **Static Placement**: Does not handle dynamic service migration
- **Single Objective**: Focuses on cost minimization without multi-objective support

## Future Enhancements

- [ ] Multi-objective optimization (latency, energy, cost)
- [ ] Dynamic service migration support
- [ ] Integration with iFogSim2 mobility models
- [ ] Support for microservice dependencies
- [ ] Machine learning-based placement policies
- [ ] Real-time adaptation based on load

## References

- **iFogSim2 Paper**: Mahmud et al., "iFogSim2: An Extended iFogSim Simulator for Mobility, Clustering, and Microservice Management in Edge and Fog Computing Environments," Journal of Systems and Software, 2022.
- **Randomized Rounding**: Raghavan & Thompson, "Randomized Rounding: A Technique for Provably Good Algorithms," Combinatorica, 1987.

## License

This project is part of the iFogSim2 framework. See the main iFogSim2 LICENSE file for details.

## Authors

Built on top of the iFogSim2 framework developed by:
- Cloud Computing and Distributed Systems (CLOUDS) Laboratory
- The University of Melbourne

## Contact

For issues and questions:
- iFogSim2 GitHub: https://github.com/Cloudslab/iFogSim
- iFogSim Forum: https://groups.google.com/forum/#!forum/ifogsim

---

**Note**: Ensure all CSV input files are properly formatted and located in the project root directory before running the simulation.
