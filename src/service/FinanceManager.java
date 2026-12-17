package service;

import model.*;

import java.time.LocalDate;
import java.util.ArrayList;

public class FinanceManager {
    // Billing
    private HospitalManager assetManager = new HospitalManager();
    private UserManager userManager = new UserManager();

    // Returns every bill.
    public ArrayList<Bill> getAllBills() {
        ArrayList<Bill> bills = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("bills.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 7) {
                continue;
            }
            bills.add(buildBill(fields));
        }

        return bills;
    }

    public Bill getBillByID(String billID) {
        ArrayList<Bill> bills = getAllBills();

        for (int i = 0; i < bills.size(); i++) {
            if (bills.get(i).getBillID().equals(billID)) {
                return bills.get(i);
            }
        }

        return null;
    }

    public String generateBillID() {
        return FileManager.nextID("BIL", "bills.txt");
    }

    public boolean addBill(Bill bill) {
        model.Appointment appointment = new ScheduleManager().getAppointmentByID(bill.getAppointmentID());
        if (appointment == null || !appointment.getStatus().equals("COMPLETED")
                || !appointment.getPatientID().equals(bill.getPatientID())
                || !Double.isFinite(bill.calculateTotal()) || bill.calculateTotal() < 0) return false;
        for (Bill existing : getAllBills()) {
            if (existing.getAppointmentID().equals(bill.getAppointmentID())) return false;
        }
        if (getBillByID(bill.getBillID()) != null) {
            return false;
        }

        return FileManager.append("bills.txt", billLineFor(bill));
    }

    public boolean updateBill(Bill bill) {
        return FileManager.update("bills.txt", bill.getBillID(), billLineFor(bill));
    }

    // Works out how much the patient's insurance pays.
    public double calculateInsuranceDiscount(String patientID, double baseRate,
                                             double serviceCharges) {
        User user = userManager.getUserByID(patientID);
        if (user == null) {
            return 0;
        }
        if (!(user instanceof Patient)) {
            return 0;
        }

        Patient patient = (Patient) user;
        String insuranceID = patient.getInsuranceID();

        if (!Validator.isNotEmpty(insuranceID)) {
            return 0;   // the patient pays by themselves
        }

        Row insurance = assetManager.getInsuranceByID(insuranceID);
        if (insurance == null) {
            return 0;
        }
        if (!insurance.text("status").equals("ACTIVE")) {
            return 0;
        }

        double subtotal = baseRate + serviceCharges;
        return subtotal * insurance.number("coveragePercent") / 100;
    }

    // Adds up the charges of the lab and imaging requests that were raised during the visit this appointment led to.
    public double calculateServiceCharges(String appointmentID) {
        ClinicalManager consultationManager = new ClinicalManager();
        ClinicalManager requestManager = new ClinicalManager();

        Row consultation =
                consultationManager.getConsultationByAppointment(appointmentID);

        if (consultation == null) {
            return 0;
        }

        ArrayList<ServiceRequest> requests =
                requestManager.getRequestsByConsultation(consultation.text("consultationID"));

        double total = 0;

        for (ServiceRequest r : requests) {
            // only work that was actually carried out is charged for
            if (r.getStatus().equals(ServiceRequest.COMPLETED)) {
                total = total + r.getCharge();
            }
        }

        return total;
    }

    // Builds a new bill for an appointment.
    public Bill createBill(String appointmentID, String patientID,
                           String specialtyID, double serviceCharges) {
        model.Appointment appointment = new ScheduleManager().getAppointmentByID(appointmentID);
        if (appointment == null || !appointment.getStatus().equals("COMPLETED")
                || !appointment.getPatientID().equals(patientID)
                || !Double.isFinite(serviceCharges) || serviceCharges < 0) return null;
        User doctor = userManager.getUserByID(appointment.getDoctorID());
        if (!(doctor instanceof model.Doctor)
                || !((model.Doctor) doctor).getSpecialtyID().equals(specialtyID)) return null;
        Row rate = assetManager.getRateBySpecialty(specialtyID);
        if (rate == null) {
            return null;
        }

        Row consultation = new ClinicalManager().getConsultationByAppointment(appointmentID);
        if (consultation != null) {
            for (ServiceRequest request : new ClinicalManager().getRequestsByConsultation(consultation.text("consultationID"))) {
                if (request.isPending() || request.isApproved()) return null;
            }
        }
        double baseRate = rate.number("baseRate");
        double discount = calculateInsuranceDiscount(patientID, baseRate, serviceCharges);
        String billID = generateBillID();

        return new Bill(billID, appointmentID, patientID,
                        baseRate, serviceCharges, discount, "UNPAID");
    }

    private Bill buildBill(String[] fields) {
        double baseRate = 0;
        double serviceCharges = 0;
        double discount = 0;

        if (Validator.isDouble(fields[3])) {
            baseRate = Double.parseDouble(fields[3]);
        }
        if (Validator.isDouble(fields[4])) {
            serviceCharges = Double.parseDouble(fields[4]);
        }
        if (Validator.isDouble(fields[5])) {
            discount = Double.parseDouble(fields[5]);
        }

        return new Bill(fields[0], fields[1], fields[2],
                        baseRate, serviceCharges, discount, fields[6]);
    }

    // The total is not written to the file - it is calculated when needed.
    private String billLineFor(Bill bill) {
        return bill.getBillID() + "|" + bill.getAppointmentID() + "|"
             + bill.getPatientID() + "|" + bill.getBaseRate() + "|"
             + bill.getServiceCharges() + "|" + bill.getInsuranceDiscount() + "|"
             + bill.getStatus();
    }

    public static final String HOSPITAL_METRICS = "Hospital Metrics Report";
    public static final String REVENUE = "Revenue Report";

    public String createReport(String type, String generatedBy) {
        String body;
        if (type.equals(HOSPITAL_METRICS)) body = hospitalMetrics();
        else if (type.equals(REVENUE)) body = revenueSummary();
        else throw new IllegalArgumentException("Unknown report type.");
        return type + "\nGenerated by " + generatedBy + " on " + java.time.LocalDate.now() + "\n\n" + body;
    }

    private String hospitalMetrics() {
        UserManager userManager = new UserManager();
        HospitalManager departmentManager = new HospitalManager();
        ScheduleManager shiftManager = new ScheduleManager();
        HospitalManager assetManager = new HospitalManager();

        String text = "";
        ArrayList<User> users = userManager.getAllUsers();

        int admins = 0;
        int managers = 0;
        int doctors = 0;
        int patients = 0;
        int active = 0;
        int inactive = 0;

        for (User u : users) {

            if (u instanceof AdminStaff) {
                admins = admins + 1;
            } else if (u instanceof MedicalManager) {
                managers = managers + 1;
            } else if (u instanceof Doctor) {
                doctors = doctors + 1;
            } else if (u instanceof Patient) {
                patients = patients + 1;
            }

            if (u.isActive()) {
                active = active + 1;
            } else {
                inactive = inactive + 1;
            }
        }

        text = text + "USERS\n";
        text = text + "  Admin Staff       : " + admins + "\n";
        text = text + "  Medical Managers  : " + managers + "\n";
        text = text + "  Doctors           : " + doctors + "\n";
        text = text + "  Patients          : " + patients + "\n";
        text = text + "  Total users       : " + users.size() + "\n";
        text = text + "  Active / Inactive : " + active + " / " + inactive + "\n\n";
        ArrayList<Row> departments = departmentManager.getAllDepartments();
        ArrayList<Row> specialties = departmentManager.getAllSpecialties();

        int activeDepartments = 0;
        for (int i = 0; i < departments.size(); i++) {
            if (departments.get(i).text("status").equals("ACTIVE")) {
                activeDepartments = activeDepartments + 1;
            }
        }

        text = text + "DEPARTMENTS AND SPECIALTIES\n";
        text = text + "  Departments       : " + departments.size()
                    + "  (active " + activeDepartments + ")\n";
        text = text + "  Specialties       : " + specialties.size() + "\n\n";
        text = text + "DOCTORS PER SPECIALTY\n";

        if (specialties.size() == 0) {
            text = text + "  No specialties have been created yet.\n";
        } else {
            for (Row s : specialties) {

                int count = 0;
                for (int j = 0; j < users.size(); j++) {
                    if (users.get(j) instanceof Doctor) {
                        Doctor doc = (Doctor) users.get(j);
                        if (doc.getSpecialtyID().equals(s.text("specialtyID"))) {
                            count = count + 1;
                        }
                    }
                }

                text = text + "  " + s.text("specialtyID") + "  " + s.text("specialtyName")
                            + "  : " + count + "\n";
            }
        }
        text = text + "\n";
        ArrayList<Shift> shifts = shiftManager.getAllShifts();

        int totalSlots = 0;
        for (int i = 0; i < shifts.size(); i++) {
            totalSlots = totalSlots + shifts.get(i).generateSlots(Shift.SLOT_MINUTES).size();
        }

        text = text + "SHIFT ROSTER\n";
        text = text + "  Shifts scheduled  : " + shifts.size() + "\n";
        text = text + "  Consultation slots: " + totalSlots + "\n\n";
        ArrayList<HospitalAsset> assets = assetManager.getAllAssets();

        int wards = 0;
        int rooms = 0;
        int labs = 0;
        int imaging = 0;
        int totalBeds = 0;
        int occupiedBeds = 0;

        for (HospitalAsset a : assets) {

            if (a != null && a.getAssetType().equals("Ward")) {
                wards = wards + 1;
                HospitalAsset w = a;
                totalBeds = totalBeds + w.getNumberOfBeds();
                occupiedBeds = occupiedBeds + w.getOccupiedBeds();
            } else if (a != null && a.getAssetType().equals("ConsultationRoom")) {
                rooms = rooms + 1;
            } else if (a != null && a.getAssetType().equals("Laboratory")) {
                labs = labs + 1;
            } else if (a != null && a.getAssetType().equals("ImagingRoom")) {
                imaging = imaging + 1;
            }
        }

        text = text + "HOSPITAL ASSETS\n";
        text = text + "  Wards             : " + wards + "\n";
        text = text + "  Consultation rooms: " + rooms + "\n";
        text = text + "  Laboratories      : " + labs + "\n";
        text = text + "  Imaging rooms     : " + imaging + "\n";
        text = text + "  Total assets      : " + assets.size() + "\n\n";
        int availableBeds = totalBeds - occupiedBeds;
        double occupancy = 0.0;
        if (totalBeds > 0) {
            occupancy = (double) occupiedBeds / totalBeds * 100;
        }

        text = text + "WARD BED OCCUPANCY\n";
        text = text + "  Total beds        : " + totalBeds + "\n";
        text = text + "  Occupied beds     : " + occupiedBeds + "\n";
        text = text + "  Available beds    : " + availableBeds + "\n";
        text = text + "  Occupancy         : " + String.format("%.2f", occupancy) + " %\n";

        return text;
    }

    private String revenueSummary() {
        FinanceManager billingManager = new FinanceManager();
        ArrayList<Bill> bills = billingManager.getAllBills();

        int paidCount = 0;
        int unpaidCount = 0;
        double totalBilled = 0;
        double totalDiscount = 0;
        double totalCollected = 0;
        double totalOutstanding = 0;

        for (Bill b : bills) {

            double amount = b.calculateTotal();
            totalBilled = totalBilled + amount;
            totalDiscount = totalDiscount + b.getInsuranceDiscount();

            if (b.isPaid()) {
                paidCount = paidCount + 1;
                totalCollected = totalCollected + amount;
            } else {
                unpaidCount = unpaidCount + 1;
                totalOutstanding = totalOutstanding + amount;
            }
        }

        String text = "";

        text = text + "BILLS\n";
        text = text + "  Bills generated   : " + bills.size() + "\n";
        text = text + "  Paid bills        : " + paidCount + "\n";
        text = text + "  Unpaid bills      : " + unpaidCount + "\n\n";

        text = text + "AMOUNTS\n";
        text = text + "  Total billed      : RM " + String.format("%.2f", totalBilled) + "\n";
        text = text + "  Insurance discount: RM " + String.format("%.2f", totalDiscount) + "\n";
        text = text + "  Collected (PAID)  : RM " + String.format("%.2f", totalCollected) + "\n";
        text = text + "  Outstanding       : RM " + String.format("%.2f", totalOutstanding) + "\n";

        if (bills.size() == 0) {
            text = text + "\nNo bills have been generated yet.\n";
        }

        return text;
    }

}
