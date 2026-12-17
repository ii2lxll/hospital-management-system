package gui;

import javax.swing.*;
import model.*;
import service.*;

public class BillingWindow extends JFrame {
    private ClinicalManager clinical = new ClinicalManager();
    private FinanceManager finance = new FinanceManager();
    private Ui.Table requests = new Ui.Table("Request", "Type", "Patient", "Detail", "Status", "Asset");
    private Ui.Table bills = new Ui.Table("Bill", "Appointment", "Patient", "Base", "Services", "Discount", "Total (RM)", "Status");

    public BillingWindow() {
        requests.reload = () -> {
            for (ServiceRequest r : clinical.getAllRequests()) {
                requests.row(r.getRequestID(), r.getRequestType(), r.getPatientID(), r.getDetail(), r.getStatus(), r.getAssignedAssetID());
            }
        };
        bills.reload = () -> {
            for (Bill b : finance.getAllBills()) {
                bills.row(b.getBillID(), b.getAppointmentID(), b.getPatientID(), b.getBaseRate(), b.getServiceCharges(), b.getInsuranceDiscount(), String.format("%.2f", b.calculateTotal()), b.getStatus());
            }
        };
        requests.action("Approve / Allocate", () -> approve());
        requests.action("Reject", () -> {
            String id = requests.selectedID();
            if (Ui.confirm(this, "Reject this request?")) { Ui.require(clinical.rejectRequest(id), "Only pending requests can be rejected."); requests.refresh(); }
        });
        requests.action("Complete Imaging", () -> {
            ServiceRequest r = clinical.getRequestByID(requests.selectedID());
            Ui.require((r != null && r.getRequestType().equals("IMAGING")) && r.isApproved(), "Choose an approved imaging request.");
            if (Ui.confirm(this, "Has this scan been performed?")) { Ui.require(clinical.completeRequest(r.getRequestID()), "Could not complete request."); requests.refresh(); }
        });
        bills.action("Generate Bill", () -> bill());
        bills.action("Mark Paid", () -> {
            Bill b = finance.getBillByID(bills.selectedID());
            Ui.require(!b.isPaid(), "This bill is already paid.");
            if (Ui.confirm(this, "Confirm payment of RM " + String.format("%.2f", b.calculateTotal()) + "?")) {
                b.markAsPaid(); Ui.require(finance.updateBill(b), "Could not save payment."); bills.refresh();
            }
        });
        requests.action("Refresh", () -> requests.refresh()); bills.action("Refresh", () -> bills.refresh());
        JTabbedPane tabs = new JTabbedPane(); tabs.add("Lab / Imaging Requests", requests); tabs.add("Bills", bills);
        requests.refresh(); bills.refresh(); Ui.open(this, "Services and Billing", tabs);
    }

    private void approve() {
        ServiceRequest r = clinical.getRequestByID(requests.selectedID());
        Ui.require(r.isPending(), "Only pending requests can be approved.");
        Ui.Form f = new Ui.Form(); JComboBox<String> asset = f.choice("Allocate asset");
        for (HospitalAsset a : new HospitalManager().getAllAssets()) {
            if (a.getStatus().equals("AVAILABLE") && (((r != null && r.getRequestType().equals("LAB")) && (a != null && a.getAssetType().equals("Laboratory")))
                    || ((r != null && r.getRequestType().equals("IMAGING")) && (a != null && a.getAssetType().equals("ImagingRoom"))))) asset.addItem(a.getAssetID() + " - " + a.getAssetName());
        }
        f.save(this, "Approve Request", () -> Ui.require(clinical.approveRequest(r.getRequestID(), Ui.id(asset)), "Could not approve request. Check the request and asset status."));
        requests.refresh();
    }

    private void bill() {
        Ui.Form f = new Ui.Form(); JComboBox<String> visit = f.choice("Completed appointment");
        for (Appointment a : new ScheduleManager().getAllAppointments()) {
            boolean billed = false;
            for (Bill b : finance.getAllBills()) if (b.getAppointmentID().equals(a.getAppointmentID())) billed = true;
            if (a.getStatus().equals(Appointment.COMPLETED) && !billed) visit.addItem(a.getAppointmentID() + " - " + a.getPatientID() + " - " + a.getDoctorID());
        }
        f.save(this, "Generate Bill", () -> {
            Appointment a = new ScheduleManager().getAppointmentByID(Ui.id(visit));
            User u = new UserManager().getUserByID(a.getDoctorID());
            Ui.require(u instanceof Doctor, "The appointment has no valid doctor.");
            Bill b = finance.createBill(a.getAppointmentID(), a.getPatientID(), ((Doctor)u).getSpecialtyID(), finance.calculateServiceCharges(a.getAppointmentID()));
            Ui.require(b != null, "Configure the doctor's consultation rate and complete or reject all outstanding requests first.");
            if (!Ui.confirm(this, "Consultation: RM " + b.getBaseRate() + "\nServices: RM " + b.getServiceCharges()
                    + "\nInsurance discount: RM " + b.getInsuranceDiscount() + "\nTotal: RM " + String.format("%.2f", b.calculateTotal()) + "\nCreate this bill?")) return;
            Ui.require(finance.addBill(b), "Could not save bill. The visit may already be billed.");
        });
        bills.refresh();
    }
}
