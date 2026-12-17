package service;

import java.util.ArrayList;
import model.Row;
import model.ServiceRequest;
import model.MedicalAssessment;
import model.Prescription;

public class ClinicalManager {
    // Clinical records
    // Consultations (consultations.txt)

    public ArrayList<Row> getAllConsultations() {
        ArrayList<Row> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("consultations.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] f = FileManager.splitLine(lines.get(i));
            if (f.length < 7) {
                continue;
            }
            list.add(new Row("consultationID,appointmentID,doctorID,patientID,consultationDate,notes,diagnosis", f[0], f[1], f[2], f[3], f[4], f[5], f[6]));
        }

        return list;
    }

    public Row getConsultationByID(String consultationID) {
        ArrayList<Row> list = getAllConsultations();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).text("consultationID").equals(consultationID)) {
                return list.get(i);
            }
        }

        return null;
    }

    // The consultations written by one doctor.
    public ArrayList<Row> getConsultationsByDoctor(String doctorID) {
        ArrayList<Row> result = new ArrayList<>();
        ArrayList<Row> all = getAllConsultations();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).text("doctorID").equals(doctorID)) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    // The consultations of one patient.
    public ArrayList<Row> getConsultationsByPatient(String patientID) {
        ArrayList<Row> result = new ArrayList<>();
        ArrayList<Row> all = getAllConsultations();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).text("patientID").equals(patientID)) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    // The consultation that came from one appointment.
    public Row getConsultationByAppointment(String appointmentID) {
        ArrayList<Row> all = getAllConsultations();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).text("appointmentID").equals(appointmentID)) {
                return all.get(i);
            }
        }

        return null;
    }

    public String generateConsultationID() {
        return FileManager.nextID("CON", "consultations.txt");
    }

    public boolean addConsultation(Row c) {
        model.Appointment appointment = new ScheduleManager().getAppointmentByID(c.text("appointmentID"));
        if (appointment == null || !appointment.isBooked()
                || !appointment.getPatientID().equals(c.text("patientID"))
                || !appointment.getDoctorID().equals(c.text("doctorID"))
                || getConsultationByAppointment(c.text("appointmentID")) != null) return false;
        if (getConsultationByID(c.text("consultationID")) != null) {
            return false;
        }

        ArrayList<String> consultations = FileManager.readAll("consultations.txt");
        ArrayList<String> appointments = FileManager.readAll("appointments.txt");
        consultations.add(consultationLineFor(c));
        appointment.markAsCompleted();
        for (int i = 0; i < appointments.size(); i++) {
            if (FileManager.splitLine(appointments.get(i))[0].equals(appointment.getAppointmentID())) {
                appointments.set(i, appointment.toFileString());
            }
        }
        return FileManager.writePair("consultations.txt", consultations, "appointments.txt", appointments);
    }

    public boolean updateConsultation(Row c) {
        return FileManager.update("consultations.txt", c.text("consultationID"),
                                  consultationLineFor(c));
    }

    private String consultationLineFor(Row c) {
        return c.text("consultationID") + "|" + c.text("appointmentID") + "|"
             + c.text("doctorID") + "|" + c.text("patientID") + "|"
             + c.text("consultationDate") + "|" + c.text("notes") + "|" + c.text("diagnosis");
    }
    // Vital signs (vitalsigns.txt)

    public ArrayList<Row> getAllVitalSigns() {
        ArrayList<Row> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("vitalsigns.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] f = FileManager.splitLine(lines.get(i));
            if (f.length < 7) {
                continue;
            }

            double temperature = 0;
            int pulse = 0;
            double weight = 0;
            double height = 0;

            if (Validator.isDouble(f[2]))  { temperature = Double.parseDouble(f[2]); }
            if (Validator.isInteger(f[4])) { pulse = Integer.parseInt(f[4]); }
            if (Validator.isDouble(f[5]))  { weight = Double.parseDouble(f[5]); }
            if (Validator.isDouble(f[6]))  { height = Double.parseDouble(f[6]); }

            list.add(new Row("recordID,consultationID,temperature,bloodPressure,pulse,weight,height", f[0], f[1], temperature, f[3], pulse, weight, height));
        }

        return list;
    }

    // A consultation has at most one set of vital signs.
    public Row getVitalSignsByConsultation(String consultationID) {
        ArrayList<Row> list = getAllVitalSigns();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).text("consultationID").equals(consultationID)) {
                return list.get(i);
            }
        }

        return null;
    }

    public String generateVitalSignsID() {
        return FileManager.nextID("VIT", "vitalsigns.txt");
    }

    public boolean addVitalSigns(Row v) {
        // only one record per consultation
        if (getVitalSignsByConsultation(v.text("consultationID")) != null) {
            return false;
        }

        return FileManager.append("vitalsigns.txt", vitalSignsLineFor(v));
    }

    public boolean updateVitalSigns(Row v) {
        return FileManager.update("vitalsigns.txt", v.text("recordID"), vitalSignsLineFor(v));
    }

    private String vitalSignsLineFor(Row v) {
        return v.text("recordID") + "|" + v.text("consultationID") + "|"
             + v.number("temperature") + "|" + v.text("bloodPressure") + "|"
             + v.whole("pulse") + "|" + v.number("weight") + "|" + v.number("height");
    }
    // Medical assessments (assessments.txt)

    public ArrayList<MedicalAssessment> getAllAssessments() {
        ArrayList<MedicalAssessment> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("assessments.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] f = FileManager.splitLine(lines.get(i));
            if (f.length < 5) {
                continue;
            }

            double reading = 0;
            if (Validator.isDouble(f[3])) {
                reading = Double.parseDouble(f[3]);
            }

            list.add(new MedicalAssessment(f[0], f[1], f[2], reading, f[4]));
        }

        return list;
    }

    public MedicalAssessment getAssessmentByID(String assessmentID) {
        ArrayList<MedicalAssessment> list = getAllAssessments();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getAssessmentID().equals(assessmentID)) {
                return list.get(i);
            }
        }

        return null;
    }

    // All the assessments recorded during one consultation.
    public ArrayList<MedicalAssessment> getAssessmentsByConsultation(String consultationID) {
        ArrayList<MedicalAssessment> result = new ArrayList<>();
        ArrayList<MedicalAssessment> all = getAllAssessments();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getConsultationID().equals(consultationID)) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    public String generateAssessmentID() {
        return FileManager.nextID("ASM", "assessments.txt");
    }

    public boolean addAssessment(MedicalAssessment a) {
        if (getAssessmentByID(a.getAssessmentID()) != null) {
            return false;
        }

        return FileManager.append("assessments.txt", assessmentLineFor(a));
    }

    private String assessmentLineFor(MedicalAssessment a) {
        return a.getAssessmentID() + "|" + a.getConsultationID() + "|"
             + a.getAssessmentTypeID() + "|" + a.getReadingValue() + "|" + a.getGrade();
    }
    // Lab results (labresults.txt)

    public ArrayList<Row> getAllLabResults() {
        ArrayList<Row> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("labresults.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] f = FileManager.splitLine(lines.get(i));
            if (f.length < 5) {
                continue;
            }
            list.add(new Row("resultID,requestID,resultValue,remarks,resultDate", f[0], f[1], f[2], f[3], f[4]));
        }

        return list;
    }

    public Row getLabResultByID(String resultID) {
        ArrayList<Row> list = getAllLabResults();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).text("resultID").equals(resultID)) {
                return list.get(i);
            }
        }

        return null;
    }

    // A lab request has at most one result.
    public Row getLabResultByRequest(String requestID) {
        ArrayList<Row> list = getAllLabResults();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).text("requestID").equals(requestID)) {
                return list.get(i);
            }
        }

        return null;
    }

    public String generateLabResultID() {
        return FileManager.nextID("RES", "labresults.txt");
    }

    public boolean addLabResult(Row r) {
        if (getLabResultByID(r.text("resultID")) != null) {
            return false;
        }
        if (getLabResultByRequest(r.text("requestID")) != null) {
            return false;
        }

        model.ServiceRequest request = getRequestByID(r.text("requestID"));
        if (!(request != null && request.getRequestType().equals("LAB")) || !request.isApproved()) return false;
        ArrayList<String> results = FileManager.readAll("labresults.txt");
        ArrayList<String> requests = FileManager.readAll("servicerequests.txt");
        results.add(labResultLineFor(r));
        for (int i = 0; i < requests.size(); i++) {
            String[] fields = FileManager.splitLine(requests.get(i));
            if (fields[0].equals(r.text("requestID"))) {
                fields[6] = model.ServiceRequest.COMPLETED;
                requests.set(i, String.join("|", fields));
            }
        }
        return FileManager.writePair("labresults.txt", results, "servicerequests.txt", requests);
    }

    public boolean updateLabResult(Row r) {
        return FileManager.update("labresults.txt", r.text("resultID"), labResultLineFor(r));
    }

    private String labResultLineFor(Row r) {
        return r.text("resultID") + "|" + r.text("requestID") + "|" + r.text("resultValue")
             + "|" + r.text("remarks") + "|" + r.text("resultDate");
    }

    // Prescriptions
    // Medications (medications.txt) - reference data, read only

    public ArrayList<Row> getAllMedications() {
        ArrayList<Row> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("medications.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] f = FileManager.splitLine(lines.get(i));
            if (f.length < 4) {
                continue;
            }

            double price = 0;
            int stock = 0;
            if (Validator.isDouble(f[2]))  { price = Double.parseDouble(f[2]); }
            if (Validator.isInteger(f[3])) { stock = Integer.parseInt(f[3]); }

            list.add(new Row("medicationID,medicationName,unitPrice,stock", f[0], f[1], price, stock));
        }

        return list;
    }

    public Row getMedicationByID(String medicationID) {
        ArrayList<Row> list = getAllMedications();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).text("medicationID").equals(medicationID)) {
                return list.get(i);
            }
        }

        return null;
    }

    public String generateMedicationID() {
        return FileManager.nextID("MED", "medications.txt");
    }

    public boolean addMedication(Row m) {
        if (getMedicationByID(m.text("medicationID")) != null) {
            return false;
        }

        return FileManager.append("medications.txt", medicationLineFor(m));
    }

    // Puts the standard medicine catalogue into medications.txt the first time the system runs.
    public void createDefaultMedicationsIfEmpty() {
        if (FileManager.readAll("medications.txt").size() > 0) {
            return;
        }

        FileManager.append("medications.txt", "MED001|Paracetamol 500mg|0.50|500");
        FileManager.append("medications.txt", "MED002|Amoxicillin 250mg|1.20|300");
        FileManager.append("medications.txt", "MED003|Ibuprofen 400mg|0.80|400");
        FileManager.append("medications.txt", "MED004|Metformin 500mg|0.90|250");
        FileManager.append("medications.txt", "MED005|Amlodipine 5mg|1.10|200");
        FileManager.append("medications.txt", "MED006|Salbutamol Inhaler|18.00|60");
        FileManager.append("medications.txt", "MED007|Cetirizine 10mg|0.60|350");
        FileManager.append("medications.txt", "MED008|Omeprazole 20mg|1.50|180");
        FileManager.append("medications.txt", "MED009|Atorvastatin 20mg|1.80|150");
        FileManager.append("medications.txt", "MED010|Insulin Injection|35.00|40");
    }

    private String medicationLineFor(Row m) {
        return m.text("medicationID") + "|" + m.text("medicationName") + "|"
             + m.number("unitPrice") + "|" + m.whole("stock");
    }
    // Prescriptions (prescriptions.txt and prescriptionitems.txt)

    // Reads every prescription and fills in its medicine lines.
    public ArrayList<Prescription> getAllPrescriptions() {
        ArrayList<Prescription> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("prescriptions.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] f = FileManager.splitLine(lines.get(i));
            if (f.length < 6) {
                continue;
            }

            Prescription p = new Prescription(f[0], f[1], f[2], f[3], f[4], f[5]);

            // put the medicine lines back onto the prescription
            ArrayList<Row> items = getItemsByPrescription(p.getPrescriptionID());
            for (int j = 0; j < items.size(); j++) {
                p.addItem(items.get(j));
            }

            list.add(p);
        }

        return list;
    }

    public Prescription getPrescriptionByID(String prescriptionID) {
        ArrayList<Prescription> list = getAllPrescriptions();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getPrescriptionID().equals(prescriptionID)) {
                return list.get(i);
            }
        }

        return null;
    }

    // The prescriptions issued during one consultation.
    public ArrayList<Prescription> getPrescriptionsByConsultation(String consultationID) {
        ArrayList<Prescription> result = new ArrayList<>();
        ArrayList<Prescription> all = getAllPrescriptions();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getConsultationID().equals(consultationID)) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    // All of one patient's prescriptions.
    public ArrayList<Prescription> getPrescriptionsByPatient(String patientID) {
        ArrayList<Prescription> result = new ArrayList<>();
        ArrayList<Prescription> all = getAllPrescriptions();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getPatientID().equals(patientID)) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    public String generatePrescriptionID() {
        return FileManager.nextID("PRE", "prescriptions.txt");
    }

    public String generateItemID() {
        return FileManager.nextID("ITM", "prescriptionitems.txt");
    }

    // Saves a prescription together with its medicine lines.
    public boolean addPrescription(Prescription p) {
        model.Row consultation = getConsultationByID(p.getConsultationID());
        if (consultation == null || !consultation.text("doctorID").equals(p.getDoctorID())
                || !consultation.text("patientID").equals(p.getPatientID())) return false;
        if (getPrescriptionByID(p.getPrescriptionID()) != null) {
            return false;
        }
        if (!p.hasItems()) {
            return false;
        }

        ArrayList<Row> items = p.getItems();

        for (int i = 0; i < items.size(); i++) {
            if (getMedicationByID(items.get(i).text("medicationID")) == null) {
                return false;
            }
        }

        ArrayList<String> headers = FileManager.readAll("prescriptions.txt");
        ArrayList<String> savedItems = FileManager.readAll("prescriptionitems.txt");
        headers.add(prescriptionLineFor(p));
        for (Row item : items) {
            if (!item.text("prescriptionID").equals(p.getPrescriptionID())) return false;
            for (String saved : savedItems) {
                if (FileManager.splitLine(saved)[0].equals(item.text("itemID"))) return false;
            }
            savedItems.add(itemLineFor(item));
        }
        return FileManager.writePair("prescriptions.txt", headers,
                "prescriptionitems.txt", savedItems);
    }

    // The medicine lines that belong to one prescription.
    public ArrayList<Row> getItemsByPrescription(String prescriptionID) {
        ArrayList<Row> result = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("prescriptionitems.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] f = FileManager.splitLine(lines.get(i));
            if (f.length < 5) {
                continue;
            }
            if (f[1].equals(prescriptionID)) {
                result.add(new Row("itemID,prescriptionID,medicationID,dosage,duration", f[0], f[1], f[2], f[3], f[4]));
            }
        }

        return result;
    }

    private String prescriptionLineFor(Prescription p) {
        return p.getPrescriptionID() + "|" + p.getConsultationID() + "|"
             + p.getDoctorID() + "|" + p.getPatientID() + "|"
             + p.getIssueDate() + "|" + p.getInstructions();
    }

    private String itemLineFor(Row item) {
        return item.text("itemID") + "|" + item.text("prescriptionID") + "|"
             + item.text("medicationID") + "|" + item.text("dosage") + "|" + item.text("duration");
    }

    // Lab and imaging requests
    public ArrayList<ServiceRequest> getAllRequests() {
        ArrayList<ServiceRequest> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("servicerequests.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] f = FileManager.splitLine(lines.get(i));
            if (f.length < 8) {
                continue;
            }
            ServiceRequest r = buildRequest(f);
            if (r != null) {
                list.add(r);
            }
        }

        return list;
    }

    public ServiceRequest getRequestByID(String requestID) {
        ArrayList<ServiceRequest> list = getAllRequests();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getRequestID().equals(requestID)) {
                return list.get(i);
            }
        }

        return null;
    }

    // The requests raised during one consultation.
    public ArrayList<ServiceRequest> getRequestsByConsultation(String consultationID) {
        ArrayList<ServiceRequest> result = new ArrayList<>();
        ArrayList<ServiceRequest> all = getAllRequests();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getConsultationID().equals(consultationID)) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    // The requests with one particular status, for example all the PENDING ones for the admin staff to look at.
    public ArrayList<ServiceRequest> getRequestsByStatus(String status) {
        ArrayList<ServiceRequest> result = new ArrayList<>();
        ArrayList<ServiceRequest> all = getAllRequests();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getStatus().equals(status)) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    // The approved lab requests that still have no result keyed in.
    public ArrayList<ServiceRequest> getApprovedLabRequests() {
        ArrayList<ServiceRequest> result = new ArrayList<>();
        ArrayList<ServiceRequest> all = getAllRequests();

        for (ServiceRequest r : all) {
            if (r.isApproved() && r.getRequestType().equals("LAB")) {
                result.add(r);
            }
        }

        return result;
    }

    public String generateLabRequestID() {
        return FileManager.nextID("LAB", "servicerequests.txt");
    }

    public String generateImagingRequestID() {
        return FileManager.nextID("IMG", "servicerequests.txt");
    }

    public boolean addRequest(ServiceRequest request) {
        if (getRequestByID(request.getRequestID()) != null) {
            return false;
        }

        return FileManager.append("servicerequests.txt", requestLineFor(request));
    }

    public boolean updateRequest(ServiceRequest request) {
        return FileManager.update("servicerequests.txt", request.getRequestID(),
                                  requestLineFor(request));
    }

    // Used by the admin staff screen.
    public boolean approveRequest(String requestID, String assetID) {
        ServiceRequest request = getRequestByID(requestID);
        if (request == null) {
            return false;
        }

        model.HospitalAsset asset = new HospitalManager().getAssetByID(assetID);
        if (asset == null || !asset.getStatus().equals("AVAILABLE")) return false;
        if ((request != null && request.getRequestType().equals("LAB")) && !(asset != null && asset.getAssetType().equals("Laboratory"))) return false;
        if ((request != null && request.getRequestType().equals("IMAGING")) && !(asset != null && asset.getAssetType().equals("ImagingRoom"))) return false;
        if (!request.approve(assetID)) {
            return false;
        }

        return updateRequest(request);
    }

    public boolean rejectRequest(String requestID) {
        ServiceRequest request = getRequestByID(requestID);
        if (request == null) {
            return false;
        }

        if (!request.reject()) {
            return false;
        }

        return updateRequest(request);
    }

    // Called after the doctor keys in the lab result.
    public boolean completeRequest(String requestID) {
        ServiceRequest request = getRequestByID(requestID);
        if (request == null) {
            return false;
        }

        if (!request.markAsCompleted()) {
            return false;
        }

        return updateRequest(request);
    }

    // Builds the right subclass using the requestType column.
    private ServiceRequest buildRequest(String[] f) {
        String requestID = f[0];
        String requestType = f[1];
        String consultationID = f[2];
        String patientID = f[3];
        String requestDate = f[4];
        String detail = f[5];
        String status = f[6];
        String assignedAssetID = f[7];

        if (requestType.equals("LAB")) {
            return new ServiceRequest("LAB", requestID, consultationID, patientID,
                                  requestDate, status, assignedAssetID, detail);

        } else if (requestType.equals("IMAGING")) {
            return new ServiceRequest("IMAGING", requestID, consultationID, patientID,
                                      requestDate, status, assignedAssetID, detail);
        }

        return null;
    }

    // getRequestType() and getDetail() are overridden by each subclass, so one line of code writes both kinds of request.
    private String requestLineFor(ServiceRequest r) {
        return r.getRequestID() + "|" + r.getRequestType() + "|"
             + r.getConsultationID() + "|" + r.getPatientID() + "|"
             + r.getRequestDate() + "|" + r.getDetail() + "|"
             + r.getStatus() + "|" + r.getAssignedAssetID();
    }
}
