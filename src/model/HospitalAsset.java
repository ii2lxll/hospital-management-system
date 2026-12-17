package model;

public class HospitalAsset {
    private String assetID, assetType, assetName, location, status, detail;
    private int numberOfBeds, occupiedBeds;

    public HospitalAsset(String assetType, String assetID, String assetName,
                         String location, String status, String detail) {
        this.assetType = assetType;
        this.assetID = assetID;
        this.assetName = assetName;
        this.location = location;
        this.status = status;
        this.detail = detail;
    }

    public HospitalAsset(String assetType, String assetID, String assetName,
                         String location, String status, int beds, int occupied) {
        this(assetType, assetID, assetName, location, status, "");
        numberOfBeds = beds;
        occupiedBeds = occupied;
    }

    public String getAssetID() { return assetID; }
    public String getAssetType() { return assetType; }
    public String getAssetName() { return assetName; }
    public String getLocation() { return location; }
    public String getStatus() { return status; }
    public String getDetail() { return detail; }
    public int getNumberOfBeds() { return numberOfBeds; }
    public int getOccupiedBeds() { return occupiedBeds; }
    public int getAvailableBeds() { return numberOfBeds - occupiedBeds; }
    public String getDetails() {
        if (assetType.equals("Ward")) return occupiedBeds + " / " + numberOfBeds + " beds occupied";
        return detail;
    }
}
