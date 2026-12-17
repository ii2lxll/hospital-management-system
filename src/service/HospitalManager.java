package service;

import java.util.ArrayList;
import model.WardAllocation;
import model.User;
import model.Patient;
import model.Row;
import model.HospitalAsset;

public class HospitalManager {
    public ArrayList<WardAllocation> getWardAllocations() {
        ArrayList<WardAllocation> allocations = new ArrayList<>();
        for (String line : FileManager.readAll("wardallocations.txt")) {
            String[] f = FileManager.splitLine(line);
            allocations.add(new WardAllocation(f[0], f[1], f[2], f[3], f[4]));
        }
        return allocations;
    }

    public int allocatedPatients(String wardID) {
        int count = 0;
        for (WardAllocation a : getWardAllocations()) {
            if (a.isActive() && a.getWardID().equals(wardID)) count++;
        }
        return count;
    }

    public boolean allocateWard(String wardID, String patientID) {
        HospitalAsset asset = getAssetByID(wardID);
        User patient = new UserManager().getUserByID(patientID);
        if (!(asset != null && asset.getAssetType().equals("Ward")) || !(patient instanceof Patient) || !patient.isActive()) return false;
        HospitalAsset ward = asset;
        if (!ward.getStatus().equals("AVAILABLE") || ward.getAvailableBeds() <= 0) return false;
        for (WardAllocation a : getWardAllocations()) {
            if (a.isActive() && a.getPatientID().equals(patientID)) return false;
        }
        WardAllocation allocation = new WardAllocation(
                FileManager.nextID("WAL", "wardallocations.txt"), wardID, patientID,
                java.time.LocalDate.now().toString(), "");
        ArrayList<String> lines = FileManager.readAll("wardallocations.txt");
        lines.add(allocation.toFileString());
        return saveWardAllocation(ward, ward.getOccupiedBeds() + 1, lines);
    }

    public boolean releaseWard(String allocationID) {
        ArrayList<String> lines = FileManager.readAll("wardallocations.txt");
        ArrayList<WardAllocation> allocations = getWardAllocations();
        for (int i = 0; i < allocations.size(); i++) {
            WardAllocation a = allocations.get(i);
            if (a.getAllocationID().equals(allocationID) && a.isActive()) {
                HospitalAsset ward = getAssetByID(a.getWardID());
                if (ward == null || ward.getOccupiedBeds() <= 0) return false;
                a.release(java.time.LocalDate.now().toString());
                lines.set(i, a.toFileString());
                return saveWardAllocation(ward, ward.getOccupiedBeds() - 1, lines);
            }
        }
        return false;
    }

    private boolean saveWardAllocation(HospitalAsset ward, int occupied, ArrayList<String> allocations) {
        HospitalAsset updated = new HospitalAsset("Ward", ward.getAssetID(), ward.getAssetName(), ward.getLocation(),
                ward.getStatus(), ward.getNumberOfBeds(), occupied);
        ArrayList<String> assets = FileManager.readAll("assets.txt");
        for (int i = 0; i < assets.size(); i++) {
            if (FileManager.splitLine(assets.get(i))[0].equals(ward.getAssetID())) {
                assets.set(i, assetLineFor(updated));
            }
        }
        return FileManager.writePair("assets.txt", assets, "wardallocations.txt", allocations);
    }

    // Departments and assessments
    // Departments (departments.txt)

    public ArrayList<Row> getAllDepartments() {
        ArrayList<Row> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("departments.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 3) {
                continue;
            }
            list.add(new Row("departmentID,departmentName,status", fields[0], fields[1], fields[2]));
        }

        return list;
    }

    public Row getDepartmentByID(String departmentID) {
        ArrayList<Row> list = getAllDepartments();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).text("departmentID").equals(departmentID)) {
                return list.get(i);
            }
        }

        return null;
    }

    // Checks whether a department name is already used.
    public boolean isDepartmentNameTaken(String name, String skipDepartmentID) {
        ArrayList<Row> list = getAllDepartments();

        for (Row d : list) {
            if (d.text("departmentID").equals(skipDepartmentID)) {
                continue;
            }
            if (d.text("departmentName").equalsIgnoreCase(name.trim())) {
                return true;
            }
        }

        return false;
    }

    public String generateDepartmentID() {
        return FileManager.nextID("DEP", "departments.txt");
    }

    public boolean addDepartment(Row department) {
        if (getDepartmentByID(department.text("departmentID")) != null) {
            return false;
        }
        if (isDepartmentNameTaken(department.text("departmentName"), "")) {
            return false;
        }

        return FileManager.append("departments.txt", departmentLineFor(department));
    }

    public boolean updateDepartment(Row department) {
        return FileManager.update("departments.txt", department.text("departmentID"),
                                  departmentLineFor(department));
    }

    // Deactivating keeps the record so the specialties that point at it still make sense.
    public boolean deactivateDepartment(String departmentID) {
        Row d = getDepartmentByID(departmentID);
        if (d == null) {
            return false;
        }

        d.set("status", "INACTIVE");
        return updateDepartment(d);
    }

    private String departmentLineFor(Row d) {
        return d.text("departmentID") + "|" + d.text("departmentName") + "|" + d.text("status");
    }
    // Specialties (specialties.txt)

    public ArrayList<Row> getAllSpecialties() {
        ArrayList<Row> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("specialties.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 3) {
                continue;
            }
            list.add(new Row("specialtyID,specialtyName,departmentID", fields[0], fields[1], fields[2]));
        }

        return list;
    }

    public Row getSpecialtyByID(String specialtyID) {
        ArrayList<Row> list = getAllSpecialties();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).text("specialtyID").equals(specialtyID)) {
                return list.get(i);
            }
        }

        return null;
    }

    // Returns the specialties that belong to one department.
    public ArrayList<Row> getSpecialtiesByDepartment(String departmentID) {
        ArrayList<Row> result = new ArrayList<>();
        ArrayList<Row> all = getAllSpecialties();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).text("departmentID").equals(departmentID)) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    public boolean isSpecialtyNameTaken(String name, String skipSpecialtyID) {
        ArrayList<Row> list = getAllSpecialties();

        for (Row s : list) {
            if (s.text("specialtyID").equals(skipSpecialtyID)) {
                continue;
            }
            if (s.text("specialtyName").equalsIgnoreCase(name.trim())) {
                return true;
            }
        }

        return false;
    }

    public String generateSpecialtyID() {
        return FileManager.nextID("SPC", "specialties.txt");
    }

    // A specialty must belong to a department that really exists.
    public boolean addSpecialty(Row specialty) {
        if (getSpecialtyByID(specialty.text("specialtyID")) != null) {
            return false;
        }
        if (getDepartmentByID(specialty.text("departmentID")) == null) {
            return false;
        }
        if (isSpecialtyNameTaken(specialty.text("specialtyName"), "")) {
            return false;
        }

        return FileManager.append("specialties.txt", specialtyLineFor(specialty));
    }

    public boolean updateSpecialty(Row specialty) {
        if (getDepartmentByID(specialty.text("departmentID")) == null) {
            return false;
        }

        return FileManager.update("specialties.txt", specialty.text("specialtyID"),
                                  specialtyLineFor(specialty));
    }

    private String specialtyLineFor(Row s) {
        return s.text("specialtyID") + "|" + s.text("specialtyName") + "|" + s.text("departmentID");
    }
    // Assessment types (assessmenttypes.txt)

    public ArrayList<Row> getAllAssessmentTypes() {
        ArrayList<Row> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("assessmenttypes.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 6) {
                continue;
            }

            double normalMax = 0;
            double borderlineMax = 0;
            if (Validator.isDouble(fields[3])) {
                normalMax = Double.parseDouble(fields[3]);
            }
            if (Validator.isDouble(fields[4])) {
                borderlineMax = Double.parseDouble(fields[4]);
            }

            list.add(new Row("typeID,typeName,unit,normalMax,borderlineMax,status", fields[0], fields[1], fields[2],
                                        normalMax, borderlineMax, fields[5]));
        }

        return list;
    }

    public Row getAssessmentTypeByID(String typeID) {
        ArrayList<Row> list = getAllAssessmentTypes();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).text("typeID").equals(typeID)) {
                return list.get(i);
            }
        }

        return null;
    }

    public boolean isAssessmentTypeNameTaken(String name, String skipTypeID) {
        ArrayList<Row> list = getAllAssessmentTypes();

        for (Row t : list) {
            if (t.text("typeID").equals(skipTypeID)) {
                continue;
            }
            if (t.text("typeName").equalsIgnoreCase(name.trim())) {
                return true;
            }
        }

        return false;
    }

    public String generateAssessmentTypeID() {
        return FileManager.nextID("ATY", "assessmenttypes.txt");
    }

    public boolean addAssessmentType(Row type) {
        if (getAssessmentTypeByID(type.text("typeID")) != null) {
            return false;
        }
        if (isAssessmentTypeNameTaken(type.text("typeName"), "")) {
            return false;
        }
        // the normal range must end before the borderline range
        if (type.number("normalMax") >= type.number("borderlineMax")) {
            return false;
        }

        return FileManager.append("assessmenttypes.txt", assessmentTypeLineFor(type));
    }

    public boolean updateAssessmentType(Row type) {
        if (type.number("normalMax") >= type.number("borderlineMax")) {
            return false;
        }

        return FileManager.update("assessmenttypes.txt", type.text("typeID"),
                                  assessmentTypeLineFor(type));
    }

    // Deactivating keeps the record so the assessments already recorded against this type still make sense.
    public boolean deactivateAssessmentType(String typeID) {
        Row t = getAssessmentTypeByID(typeID);
        if (t == null) {
            return false;
        }

        t.set("status", "INACTIVE");
        return FileManager.update("assessmenttypes.txt", typeID, assessmentTypeLineFor(t));
    }

    private String assessmentTypeLineFor(Row t) {
        return t.text("typeID") + "|" + t.text("typeName") + "|" + t.text("unit") + "|"
             + t.number("normalMax") + "|" + t.number("borderlineMax") + "|" + t.text("status");
    }

    // Assets, rates and insurance
    // Returns every asset in the system.
    public ArrayList<HospitalAsset> getAllAssets() {
        ArrayList<HospitalAsset> assets = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("assets.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 7) {
                continue;
            }
            HospitalAsset asset = buildAsset(fields);
            if (asset != null) {
                assets.add(asset);
            }
        }

        return assets;
    }

    // Finds one asset by ID.
    public HospitalAsset getAssetByID(String assetID) {
        ArrayList<String> lines = FileManager.readAll("assets.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 7) {
                continue;
            }
            if (fields[0].equals(assetID)) {
                return buildAsset(fields);
            }
        }

        return null;
    }

    // Creates the next asset ID for an asset type, for example WRD003.
    public String generateAssetID(String type) {
        String prefix;
        if (type.equals("Ward")) prefix = "WRD";
        else if (type.equals("ConsultationRoom")) prefix = "ROM";
        else if (type.equals("Laboratory")) prefix = "LBR";
        else if (type.equals("ImagingRoom")) prefix = "XRR";
        else throw new IllegalArgumentException("Unknown asset type.");
        return FileManager.nextID(prefix, "assets.txt");
    }

    public boolean addAsset(HospitalAsset asset) {
        if (getAssetByID(asset.getAssetID()) != null) return false;
        return FileManager.append("assets.txt", assetLineFor(asset));
    }

    public boolean updateAsset(HospitalAsset asset) {
        if (asset.getAssetType().equals("Ward")) {
            if (asset.getNumberOfBeds() < 1 || asset.getOccupiedBeds() < allocatedPatients(asset.getAssetID())
                    || asset.getOccupiedBeds() > asset.getNumberOfBeds()) return false;
        }
        return FileManager.update("assets.txt", asset.getAssetID(), assetLineFor(asset));
    }

    private HospitalAsset buildAsset(String[] fields) {
        String type = fields[1];
        if (type.equals("Ward")) {
            int beds = Validator.isInteger(fields[5]) ? Integer.parseInt(fields[5]) : 0;
            int occupied = Validator.isInteger(fields[6]) ? Integer.parseInt(fields[6]) : 0;
            return new HospitalAsset(type, fields[0], fields[2], fields[3], fields[4], beds, occupied);
        }
        if (type.equals("ConsultationRoom") || type.equals("Laboratory") || type.equals("ImagingRoom")) {
            return new HospitalAsset(type, fields[0], fields[2], fields[3], fields[4], fields[5]);
        }
        return null;
    }

    private String assetLineFor(HospitalAsset asset) {
        String common = asset.getAssetID() + "|" + asset.getAssetType() + "|"
                + asset.getAssetName() + "|" + asset.getLocation() + "|" + asset.getStatus() + "|";
        if (asset.getAssetType().equals("Ward")) {
            return common + asset.getNumberOfBeds() + "|" + asset.getOccupiedBeds();
        }
        return common + asset.getDetail() + "|";
    }
    public ArrayList<Row> getAllRates() {
        ArrayList<Row> rates = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("rates.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 4) {
                continue;
            }
            Row rate = buildRate(fields);
            if (rate != null) {
                rates.add(rate);
            }
        }

        return rates;
    }

    // Finds one rate by its rate ID.
    public Row getRateByID(String rateID) {
        ArrayList<Row> rates = getAllRates();

        for (int i = 0; i < rates.size(); i++) {
            if (rates.get(i).text("rateID").equals(rateID)) {
                return rates.get(i);
            }
        }

        return null;
    }

    // Finds the rate that applies to a specialty.
    public Row getRateBySpecialty(String specialtyID) {
        ArrayList<Row> rates = getAllRates();

        for (int i = 0; i < rates.size(); i++) {
            if (rates.get(i).text("specialtyID").equals(specialtyID)) {
                return rates.get(i);
            }
        }

        return null;
    }

    public String generateRateID() {
        return FileManager.nextID("RTE", "rates.txt");
    }

    // Adds a rate.
    public boolean addRate(Row rate) {
        if (getRateBySpecialty(rate.text("specialtyID")) != null) {
            return false;
        }

        return FileManager.append("rates.txt", rateLineFor(rate));
    }

    public boolean updateRate(Row rate) {
        return FileManager.update("rates.txt", rate.text("rateID"), rateLineFor(rate));
    }

    private Row buildRate(String[] fields) {
        double baseRate = 0;
        if (Validator.isDouble(fields[2])) {
            baseRate = Double.parseDouble(fields[2]);
        }

        return new Row("rateID,specialtyID,baseRate,effectiveDate", fields[0], fields[1], baseRate, fields[3]);
    }

    private String rateLineFor(Row rate) {
        return rate.text("rateID") + "|" + rate.text("specialtyID") + "|"
             + rate.number("baseRate") + "|" + rate.text("effectiveDate");
    }
    // Row networks (insurance.txt)

    // Returns every insurance network.
    public ArrayList<Row> getAllInsurance() {
        ArrayList<Row> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("insurance.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 4) {
                continue;
            }
            Row insurance = buildInsurance(fields);
            if (insurance != null) {
                list.add(insurance);
            }
        }

        return list;
    }

    public Row getInsuranceByID(String insuranceID) {
        ArrayList<Row> list = getAllInsurance();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).text("insuranceID").equals(insuranceID)) {
                return list.get(i);
            }
        }

        return null;
    }

    public String generateInsuranceID() {
        return FileManager.nextID("INS", "insurance.txt");
    }

    public boolean addInsurance(Row insurance) {
        if (getInsuranceByID(insurance.text("insuranceID")) != null) {
            return false;
        }

        return FileManager.append("insurance.txt", insuranceLineFor(insurance));
    }

    public boolean updateInsurance(Row insurance) {
        return FileManager.update("insurance.txt", insurance.text("insuranceID"),
                                  insuranceLineFor(insurance));
    }

    // Removing an insurance network means setting it to INACTIVE.
    public boolean deactivateInsurance(String insuranceID) {
        Row insurance = getInsuranceByID(insuranceID);
        if (insurance == null) {
            return false;
        }

        insurance.set("status", "INACTIVE");
        return updateInsurance(insurance);
    }

    private Row buildInsurance(String[] fields) {
        double coverage = 0;
        if (Validator.isDouble(fields[2])) {
            coverage = Double.parseDouble(fields[2]);
        }

        return new Row("insuranceID,providerName,coveragePercent,status", fields[0], fields[1], coverage, fields[3]);
    }

    private String insuranceLineFor(Row insurance) {
        return insurance.text("insuranceID") + "|" + insurance.text("providerName") + "|"
             + insurance.number("coveragePercent") + "|" + insurance.text("status");
    }
}
