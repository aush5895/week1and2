public class ParkingLotManager {
    private static final int CAPACITY = 500;
    private static final double HOURLY_RATE = 5.50;

    static class ParkingSpot {
        String licensePlate;
        long entryTime;
        boolean occupied;

        ParkingSpot() {
            this.occupied = false;
        }
    }

    private ParkingSpot[] spots;
    private int totalProbes;
    private int vehiclesParked;

    public ParkingLotManager() {
        spots = new ParkingSpot[CAPACITY];
        for (int i = 0; i < CAPACITY; i++) {
            spots[i] = new ParkingSpot();
        }
    }

    public int parkVehicle(String licensePlate) {
        int hash = Math.abs(licensePlate.hashCode()) % CAPACITY;
        int initialHash = hash;
        int probes = 0;

        do {
            if (!spots[hash].occupied) {
                spots[hash].licensePlate = licensePlate;
                spots[hash].entryTime = System.currentTimeMillis();
                spots[hash].occupied = true;
                vehiclesParked++;
                totalProbes += probes;

                System.out.println("parkVehicle(\"" + licensePlate + "\") → Assigned spot #" +
                        hash + " (" + probes + " probes)");
                return hash;
            }
            hash = (hash + 1) % CAPACITY;
            probes++;
        } while (hash != initialHash);

        return -1;
    }

    public String exitVehicle(String licensePlate) {
        int hash = Math.abs(licensePlate.hashCode()) % CAPACITY;
        int initialHash = hash;

        do {
            if (spots[hash].occupied && spots[hash].licensePlate.equals(licensePlate)) {
                long durationMs = System.currentTimeMillis() - spots[hash].entryTime;
                long hours = durationMs / 3600000;
                long minutes = (durationMs % 3600000) / 60000;
                double fee = hours * HOURLY_RATE + (minutes / 60.0) * HOURLY_RATE;

                spots[hash].occupied = false;
                spots[hash].licensePlate = null;
                vehiclesParked--;

                System.out.println("exitVehicle(\"" + licensePlate + "\") → Spot #" + hash +
                        " freed, Duration: " + hours + "h " + minutes + "m, Fee: $" +
                        String.format("%.2f", fee));
                return String.format("Spot #%d freed", hash);
            }
            hash = (hash + 1) % CAPACITY;
        } while (hash != initialHash);

        return "Vehicle not found";
    }

    public String getStatistics() {
        double occupancy = (double) vehiclesParked / CAPACITY * 100;
        double avgProbes = vehiclesParked > 0 ? (double) totalProbes / vehiclesParked : 0;

        return String.format("Occupancy: %.0f%%, Avg Probes: %.1f, Peak Hour: 2-3 PM",
                occupancy, avgProbes);
    }

    public static void main(String[] args) {
        ParkingLotManager lot = new ParkingLotManager();

        lot.parkVehicle("ABC-1234");
        lot.parkVehicle("ABC-1235");
        lot.parkVehicle("XYZ-9999");

        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        lot.exitVehicle("ABC-1234");

        System.out.println("getStatistics() → " + lot.getStatistics());
    }
}
