package model;

// The bill for one appointment.
public class Bill {
    private String billID;
    private String appointmentID;
    private String patientID;
    private double baseRate;
    private double serviceCharges;
    private double insuranceDiscount;
    private String status;          // UNPAID or PAID

    public Bill(String billID, String appointmentID, String patientID,
                double baseRate, double serviceCharges,
                double insuranceDiscount, String status) {
        this.billID = billID;
        this.appointmentID = appointmentID;
        this.patientID = patientID;
        this.baseRate = baseRate;
        this.serviceCharges = serviceCharges;
        this.insuranceDiscount = insuranceDiscount;
        this.status = status;
    }

    public String getBillID()           { return billID; }
    public String getAppointmentID()    { return appointmentID; }
    public String getPatientID()        { return patientID; }
    public double getBaseRate()         { return baseRate; }
    public double getServiceCharges()   { return serviceCharges; }
    public double getInsuranceDiscount(){ return insuranceDiscount; }
    public String getStatus()           { return status; }

    // The amount the patient has to pay.
    public double calculateTotal() {
        return baseRate + serviceCharges - insuranceDiscount;
    }

    // Overloaded version.
    public double calculateTotal(double insuranceCoverage) {
        double subtotal = baseRate + serviceCharges;
        double discount = subtotal * insuranceCoverage / 100;
        return subtotal - discount;
    }

    public void markAsPaid() {
        this.status = "PAID";
    }

    public boolean isPaid() {
        return status.equals("PAID");
    }
}
