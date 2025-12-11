package org.example.jsprr;

public class BaseStationDevice {
    private final String name;
    private final double storageCapacity;
    private final double computeCapacity;
    private final double uplinkCapacity;
    private final double downlinkCapacity;

    private double storageUsed;
    private double computeUsed;
    private double uplinkUsed;
    private double downlinkUsed;

    // For analytics tracking (optional)
    private double totalLatencyHandled;
    private int serviceCount;

    public BaseStationDevice(String name, double storageCapacity, double computeCapacity,
                             double uplinkCapacity, double downlinkCapacity) {
        this.name = name;
        this.storageCapacity = storageCapacity;
        this.computeCapacity = computeCapacity;
        this.uplinkCapacity = uplinkCapacity;
        this.downlinkCapacity = downlinkCapacity;
        this.storageUsed = 0;
        this.computeUsed = 0;
        this.uplinkUsed = 0;
        this.downlinkUsed = 0;
        this.totalLatencyHandled = 0;
        this.serviceCount = 0;
    }

    // --- Getters ---
    public String getName() { return name; }
    public double getStorageCapacity() { return storageCapacity; }
    public double getComputeCapacity() { return computeCapacity; }
    public double getUplinkCapacity() { return uplinkCapacity; }
    public double getDownlinkCapacity() { return downlinkCapacity; }

    public double getStorageUsed() { return storageUsed; }
    public double getComputeUsed() { return computeUsed; }
    public double getUplinkUsed() { return uplinkUsed; }
    public double getDownlinkUsed() { return downlinkUsed; }

    // --- Resource usage ratios (for analytics) ---
    public double getStorageUtilization() { return storageCapacity > 0 ? (storageUsed / storageCapacity) * 100 : 0; }
    public double getComputeUtilization() { return computeCapacity > 0 ? (computeUsed / computeCapacity) * 100 : 0; }
    public double getUplinkUtilization() { return uplinkCapacity > 0 ? (uplinkUsed / uplinkCapacity) * 100 : 0; }
    public double getDownlinkUtilization() { return downlinkCapacity > 0 ? (downlinkUsed / downlinkCapacity) * 100 : 0; }

    // --- Deployment and Resource Management ---
    public synchronized boolean deploy(ServiceModule svc) {
        if (storageUsed + svc.getStorageReq() <= storageCapacity &&
            computeUsed + svc.getComputeReq() <= computeCapacity &&
            uplinkUsed + svc.getUplinkReq() <= uplinkCapacity &&
            downlinkUsed + svc.getDownlinkReq() <= downlinkCapacity) {

            storageUsed += svc.getStorageReq();
            computeUsed += svc.getComputeReq();
            uplinkUsed += svc.getUplinkReq();
            downlinkUsed += svc.getDownlinkReq();

            serviceCount++;
            return true;
        }
        return false;
    }

    public synchronized void reserveCompute(double req) { computeUsed += req; }
    public synchronized void reserveUplink(double req) { uplinkUsed += req; }
    public synchronized void reserveDownlink(double req) { downlinkUsed += req; }

    public synchronized void freeResources(ServiceModule svc) {
        storageUsed = Math.max(0, storageUsed - svc.getStorageReq());
        computeUsed = Math.max(0, computeUsed - svc.getComputeReq());
        uplinkUsed = Math.max(0, uplinkUsed - svc.getUplinkReq());
        downlinkUsed = Math.max(0, downlinkUsed - svc.getDownlinkReq());
        serviceCount = Math.max(0, serviceCount - 1);
    }

    public synchronized void resetUsage() {
        storageUsed = 0;
        computeUsed = 0;
        uplinkUsed = 0;
        downlinkUsed = 0;
        serviceCount = 0;
        totalLatencyHandled = 0;
    }

    // --- Analytics helpers ---
    public void recordLatency(double latencyMs) {
        totalLatencyHandled += latencyMs;
    }

    public double getAverageLatency() {
        return serviceCount > 0 ? totalLatencyHandled / serviceCount : 0;
    }

    public String getUtilizationReport() {
        return String.format(
            "Node %-10s | CPU: %6.2f%% | Storage: %6.2f%% | UL: %6.2f%% | DL: %6.2f%% | Avg Lat: %.2f ms | Services: %d",
            name, getComputeUtilization(), getStorageUtilization(),
            getUplinkUtilization(), getDownlinkUtilization(),
            getAverageLatency(), serviceCount
        );
    }
}

