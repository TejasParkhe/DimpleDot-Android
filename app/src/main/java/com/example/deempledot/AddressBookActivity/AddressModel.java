package com.example.deempledot.AddressBookActivity;

public class AddressModel {
    private String id;
    private String fullAddress;
    private String houseNo;
    private String roadName;
    private String city;
    private String pincode;
    private String type; // Home, Work, Other
    private double latitude;
    private double longitude;

    public AddressModel() {} // Required for Firebase

    public AddressModel(String id, String fullAddress, String houseNo, String roadName, String city, String pincode, String type, double latitude, double longitude) {
        this.id = id;
        this.fullAddress = fullAddress;
        this.houseNo = houseNo;
        this.roadName = roadName;
        this.city = city;
        this.pincode = pincode;
        this.type = type;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    // Getters
    public String getId() { return id; }
    public String getFullAddress() { return fullAddress; }
    public String getHouseNo() { return houseNo; }
    public String getRoadName() { return roadName; }
    public String getCity() { return city; }
    public String getPincode() { return pincode; }
    public String getType() { return type; }
    // Added getters for coordinates
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
}