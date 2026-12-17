package gui;

import javax.swing.*;
import model.*;
import service.*;

public class HospitalWindow extends JFrame {
    private HospitalManager hospital = new HospitalManager();
    private Ui.Table assets = new Ui.Table("ID", "Type", "Name", "Location", "Status", "Details");
    private Ui.Table allocations = new Ui.Table("Allocation", "Ward", "Patient", "Admitted", "Released");
    private Ui.Table rates = new Ui.Table("ID", "Specialty", "Base Rate", "Effective Date");
    private Ui.Table insurance = new Ui.Table("ID", "Provider", "Coverage %", "Status");

    public HospitalWindow() {
        allocations.reload = () -> {
            for (WardAllocation a : hospital.getWardAllocations()) {
                allocations.row(a.getAllocationID(), a.getWardID(), a.getPatientID(),
                        a.getAdmittedDate(), a.isActive() ? "Still allocated" : a.getReleasedDate());
            }
        };
        allocations.action("Allocate Ward", () -> allocateWard());
        allocations.action("Release Ward", () -> {
            String id = allocations.selectedID();
            if (Ui.confirm(this, "Release this patient's ward place?")) {
                Ui.require(hospital.releaseWard(id), "This allocation has already been released.");
                allocations.refresh();
                assets.refresh();
            }
        });
        assets.reload = () -> {
            for (HospitalAsset a : hospital.getAllAssets()) {
                assets.row(a.getAssetID(), a.getAssetType(), a.getAssetName(), a.getLocation(), a.getStatus(), a.getDetails());
            }
        };
        rates.reload = () -> {
            for (Row r : hospital.getAllRates()) {
                rates.row(r.text("rateID"), r.text("specialtyID"), r.number("baseRate"), r.text("effectiveDate"));
            }
        };
        insurance.reload = () -> {
            for (Row i : hospital.getAllInsurance()) {
                insurance.row(i.text("insuranceID"), i.text("providerName"), i.number("coveragePercent"), i.text("status"));
            }
        };
        assets.action("Add", () -> {
            String type = (String) JOptionPane.showInputDialog(this, "Asset type", "Add Asset", JOptionPane.PLAIN_MESSAGE,
                    null, new String[]{"Ward", "ConsultationRoom", "Laboratory", "ImagingRoom"}, "Ward");
            if (type != null) asset(null, type);
        });
        assets.action("Edit", () -> { HospitalAsset a = hospital.getAssetByID(assets.selectedID()); asset(a, a.getAssetType()); });
        assets.action("Allocate Consultation Room", () -> allocateRoom());
        assets.action("Ward Occupancy", () -> occupancy());
        rates.action("Add", () -> rate(null));
        rates.action("Edit", () -> rate(hospital.getRateByID(rates.selectedID())));
        insurance.action("Add", () -> insurance(null));
        insurance.action("Edit", () -> insurance(hospital.getInsuranceByID(insurance.selectedID())));
        JTabbedPane tabs = new JTabbedPane();
        tabs.add("Hospital Assets", assets); tabs.add("Ward Allocations", allocations); tabs.add("Consultation Rates", rates); tabs.add("Insurance", insurance);
        assets.refresh(); allocations.refresh(); rates.refresh(); insurance.refresh();
        Ui.open(this, "Hospital Setup", tabs);
    }

    private void allocateRoom() {
        ScheduleManager schedule = new ScheduleManager();
        Ui.Form form = new Ui.Form();
        JComboBox<String> shifts = form.choice("Doctor shift");
        JComboBox<String> rooms = form.choice("Consultation room", "(none)");
        String today = java.time.LocalDate.now().toString();
        for (Shift shift : schedule.getAllShifts()) {
            if (shift.getShiftDate().compareTo(today) >= 0) {
                shifts.addItem(shift.getShiftID() + " - " + shift.getDoctorID() + " "
                        + shift.getShiftDate() + " " + shift.getStartTime() + "–" + shift.getEndTime()
                        + " (room: " + shift.getRoomID() + ")");
            }
        }
        for (HospitalAsset asset : hospital.getAllAssets()) {
            if ((asset != null && asset.getAssetType().equals("ConsultationRoom")) && asset.getStatus().equals("AVAILABLE")) {
                rooms.addItem(asset.getAssetID() + " - " + asset.getAssetName());
            }
        }
        form.save(this, "Allocate Consultation Room", () -> {
            Shift old = schedule.getShiftByID(Ui.id(shifts));
            Shift updated = new Shift(old.getShiftID(), old.getDoctorID(), old.getShiftDate(),
                    old.getStartTime(), old.getEndTime(), Ui.id(rooms));
            Ui.require(schedule.updateShift(updated), "Cannot allocate: the room may be unavailable or overlap another shift.");
        });
    }

    private void allocateWard() {
        Ui.Form form = new Ui.Form();
        JComboBox<String> patient = form.choice("Patient");
        JComboBox<String> ward = form.choice("Ward");
        for (User user : new UserManager().getAllUsers()) {
            if (user instanceof Patient && user.isActive()) {
                patient.addItem(user.getUserID() + " - " + user.getFullName());
            }
        }
        for (HospitalAsset asset : hospital.getAllAssets()) {
            if ((asset != null && asset.getAssetType().equals("Ward")) && asset.getStatus().equals("AVAILABLE")) {
                HospitalAsset w = asset;
                if (w.getAvailableBeds() > 0) {
                    ward.addItem(w.getAssetID() + " - " + w.getAssetName() + " (" + w.getAvailableBeds() + " free)");
                }
            }
        }
        form.save(this, "Allocate Ward", () -> {
            Ui.require(hospital.allocateWard(Ui.id(ward), Ui.id(patient)),
                    "Cannot allocate: check ward capacity and whether the patient already has a ward.");
        });
        allocations.refresh();
        assets.refresh();
    }

    private void asset(HospitalAsset old, String type) {
        Ui.Form f = new Ui.Form();
        JTextField name = f.field("Name", old == null ? "" : old.getAssetName());
        JTextField location = f.field("Location", old == null ? "" : old.getLocation());
        JComboBox<String> status = f.choice("Status", "AVAILABLE", "OCCUPIED", "MAINTENANCE");
        if (old != null) status.setSelectedItem(old.getStatus());
        String detail = old == null ? "" : old.getDetail();
        String label = "Machine type";
        if (type.equals("Ward")) {
            label = "Total beds";
        } else if (type.equals("ConsultationRoom")) {
            label = "Room type";
        } else if (type.equals("Laboratory")) {
            label = "Lab type";
        }
        JTextField extra = f.field(label,
                (old != null && old.getAssetType().equals("Ward")) ? "" + old.getNumberOfBeds() : detail);
        JTextField occupied = type.equals("Ward") ? f.field("Occupied beds", old == null ? "0" : "" + old.getOccupiedBeds()) : null;
        String assetName = type;

        if (type.equals("ConsultationRoom")) {
            assetName = "Consultation Room";
        } else if (type.equals("ImagingRoom")) {
            assetName = "Imaging Room";
        }

        String title;
        if (old == null) {
            title = "Add " + assetName;
        } else {
            title = "Edit " + assetName;
        }
        f.save(this, title, () -> {
            String id = old == null ? hospital.generateAssetID(type) : old.getAssetID();
            String n = Ui.required(name, "Name"), place = Ui.required(location, "Location"), state = Ui.selected(status);
            HospitalAsset a;
            if (type.equals("Ward")) {
                int beds = Ui.whole(extra, "Total beds", 1, 10000);
                int used = Ui.whole(occupied, "Occupied beds", 0, beds);
                a = new HospitalAsset("Ward", id, n, place, state, beds, used);
            } else {
                a = new HospitalAsset(type, id, n, place, state, Ui.required(extra, "Room / lab / machine type"));
            }
            Ui.require(old == null ? hospital.addAsset(a) : hospital.updateAsset(a), "Could not save asset. Occupied beds cannot be fewer than its active patient allocations.");
        });
        assets.refresh();
    }

    private void rate(Row old) {
        Ui.Form f = new Ui.Form();
        JComboBox<String> specialty = f.choice("Specialty");
        for (Row s : hospital.getAllSpecialties()) specialty.addItem(s.text("specialtyID") + " - " + s.text("specialtyName"));
        if (old != null) { Ui.selectID(specialty, old.text("specialtyID")); specialty.setEnabled(false); }
        JTextField amount = f.field("Base rate (RM)", old == null ? "" : "" + old.number("baseRate"));
        JTextField date = f.field("Effective date", old == null ? java.time.LocalDate.now().toString() : old.text("effectiveDate"));
        f.save(this, "Consultation Rate", () -> {
            Row r = new Row("rateID,specialtyID,baseRate,effectiveDate", old == null ? hospital.generateRateID() : old.text("rateID"),
                    Ui.id(specialty), Ui.number(amount, "Rate", 0.01, 1000000), Ui.date(date));
            Ui.require(old == null ? hospital.addRate(r) : hospital.updateRate(r), "Cannot save: this specialty may already have a rate.");
        });
        rates.refresh();
    }

    private void insurance(Row old) {
        Ui.Form f = new Ui.Form();
        JTextField name = f.field("Provider", old == null ? "" : old.text("providerName"));
        JTextField coverage = f.field("Coverage %", old == null ? "" : "" + old.number("coveragePercent"));
        JComboBox<String> status = f.choice("Status", "ACTIVE", "INACTIVE");
        if (old != null) status.setSelectedItem(old.text("status"));
        f.save(this, "Insurance", () -> {
            Row i = new Row("insuranceID,providerName,coveragePercent,status", old == null ? hospital.generateInsuranceID() : old.text("insuranceID"),
                    Ui.required(name, "Provider"), Ui.number(coverage, "Coverage", 0, 100), Ui.selected(status));
            Ui.require(old == null ? hospital.addInsurance(i) : hospital.updateInsurance(i), "Could not save insurance.");
        });
        insurance.refresh();
    }

    private void occupancy() {
        StringBuilder text = new StringBuilder();
        int beds = 0, used = 0;
        for (HospitalAsset a : hospital.getAllAssets()) {
            if (a != null && a.getAssetType().equals("Ward")) {
                HospitalAsset w = a;
                beds += w.getNumberOfBeds(); used += w.getOccupiedBeds();
                text.append(w.getAssetName()).append(": ").append(w.getOccupiedBeds()).append(" / ")
                    .append(w.getNumberOfBeds()).append(" occupied; ").append(w.getAvailableBeds()).append(" free\n");
            }
        }
        text.append("\nTOTAL: ").append(used).append(" / ").append(beds).append(" occupied; ").append(beds - used).append(" free.");
        Ui.showText(this, "Ward Occupancy", text.toString());
    }
}
