package org.example.jsprr;

import java.io.*;
import java.util.*;

public class MainJSPRRSimulation {

    public static void main(String[] args) {
        try {
            // ========================
            // 1. Load Base Stations and Cloud from CSV
            // ========================
            Map<String, BaseStationDevice> deviceMap = new HashMap<>();
            List<BaseStationDevice> bases = new ArrayList<>();

            System.out.println("📡 Loading base stations...");
            try (BufferedReader br = new BufferedReader(new FileReader("base_stations.csv"))) {
                String line = br.readLine(); // skip header
                while ((line = br.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    String[] parts = line.split(",");

                    // Handle missing values safely
                    String id = safeGet(parts, 0, "UNKNOWN");
                    int storage = safeParseInt(parts, 1, 100);
                    int compute = safeParseInt(parts, 2, 50);
                    int ram = safeParseInt(parts, 3, 16);
                    int bw = safeParseInt(parts, 4, 100);
                    boolean isCloud = safeParseBoolean(parts, 5, false);
                    int cloudLatency = safeParseInt(parts, 6, 0);

                    BaseStationDevice dev = isCloud
                            ? new CloudDevice(id, storage, compute, ram, bw, cloudLatency)
                            : new BaseStationDevice(id, storage, compute, ram, bw);

                    bases.add(dev);
                    deviceMap.put(id, dev);
                }
            } catch (FileNotFoundException e) {
                System.err.println("❌ Missing file: base_stations.csv");
                return;
            }

            // ========================
            // 2. Load Network Topology
            // ========================
            System.out.println("🌐 Loading network topology...");
            NetworkTopology topo = new NetworkTopology();
            for (BaseStationDevice b : bases) topo.addNode(b);

            try (BufferedReader br = new BufferedReader(new FileReader("links.csv"))) {
                String line = br.readLine(); // skip header
                while ((line = br.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    String[] parts = line.split(",");
                    if (parts.length < 5) continue;

                    String id = parts[0];
                    BaseStationDevice from = deviceMap.get(parts[1]);
                    BaseStationDevice to = deviceMap.get(parts[2]);
                    double cap = safeParseDouble(parts, 3, 100.0);
                    double lat = safeParseDouble(parts, 4, 10.0);

                    if (from != null && to != null)
                        topo.addLink(new Link(id, from, to, cap, lat));
                }
            } catch (FileNotFoundException e) {
                System.err.println("❌ Missing file: links.csv");
                return;
            }

            // ========================
            // 3. Load Services
            // ========================
            System.out.println("⚙️ Loading services...");
            List<ServiceModule> services = new ArrayList<>();
            Map<String, ServiceModule> serviceMap = new HashMap<>();

            try (BufferedReader br = new BufferedReader(new FileReader("services.csv"))) {
                String line = br.readLine(); // skip header
                while ((line = br.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    String[] parts = line.split(",");
                    if (parts.length < 5) continue;

                    ServiceModule s = new ServiceModule(
                            parts[0],
                            safeParseInt(parts, 1, 10),
                            safeParseInt(parts, 2, 10),
                            safeParseInt(parts, 3, 1),
                            safeParseInt(parts, 4, 1)
                    );
                    services.add(s);
                    serviceMap.put(s.getName(), s);
                }
            } catch (FileNotFoundException e) {
                System.err.println("❌ Missing file: services.csv");
                return;
            }

            // ========================
            // 4. Load Communication Demands
            // ========================
            System.out.println("🔗 Loading communication demands...");
            List<CommDemand> commDemands = new ArrayList<>();

            try (BufferedReader br = new BufferedReader(new FileReader("demands.csv"))) {
                String line = br.readLine(); // skip header
                while ((line = br.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    String[] parts = line.split(",");
                    if (parts.length < 3) continue;

                    ServiceModule from = serviceMap.get(parts[0]);
                    ServiceModule to = serviceMap.get(parts[1]);
                    int bw = safeParseInt(parts, 2, 1);

                    if (from != null && to != null)
                        commDemands.add(new CommDemand(from, to, bw));
                }
            } catch (FileNotFoundException e) {
                System.err.println("❌ Missing file: demands.csv");
                return;
            }

            // ========================
            // 5. Solve LP and Randomized Rounding
            // ========================
            System.out.println("\n🧮 Solving LP...");
            ILPFormulation ilp = new ILPFormulation();
            double[][] x = ilp.solveLP(bases, services);

            System.out.println("\nLP fractional solution:");
            for (int i = 0; i < services.size(); i++) {
                System.out.println(services.get(i).getName() + ": " + Arrays.toString(x[i]));
            }

            RandomizedRounding rr = new RandomizedRounding();
            PlacementResult placement = rr.roundWithRouting(x, bases, services, commDemands, topo);

            // ========================
            // 6. Print Final Placement
            // ========================
            System.out.println("\n📦 Final placement:");
            for (ServiceModule s : services) {
                BaseStationDevice b = placement.getBase(s);
                System.out.println(" - " + s.getName() + " -> " + (b != null ? b.getName() : "NOT PLACED"));
            }

            // ========================
            // 7. Print Link Usage
            // ========================
            System.out.println("\n📶 Link usages:");
            for (Link l : topo.getLinks()) {
                System.out.printf("%s (%s-%s): used %.2f / cap %.2f\n",
                        l.getId(), l.getA().getName(), l.getB().getName(),
                        l.getUsedBandwidth(), l.getCapacity());
            }

            System.out.println("\n✅ Simulation completed successfully.");

        } catch (Exception e) {
            System.err.println("\n❌ Unexpected error during simulation: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ========================
    // 🔒 Safe Parsing Helpers
    // ========================
    private static String safeGet(String[] arr, int idx, String def) {
        return idx < arr.length ? arr[idx].trim() : def;
    }

    private static int safeParseInt(String[] arr, int idx, int def) {
        try {
            return idx < arr.length ? Integer.parseInt(arr[idx].trim()) : def;
        } catch (Exception e) {
            return def;
        }
    }

    private static double safeParseDouble(String[] arr, int idx, double def) {
        try {
            return idx < arr.length ? Double.parseDouble(arr[idx].trim()) : def;
        } catch (Exception e) {
            return def;
        }
    }

    private static boolean safeParseBoolean(String[] arr, int idx, boolean def) {
        if (idx >= arr.length) return def;
        String val = arr[idx].trim().toLowerCase();
        return val.equals("true") || val.equals("1") || val.equals("yes");
    }
}

