package gui;

import java.awt.Component;
import javax.swing.*;
import model.*;
import service.*;

public class ManagerWindow extends JFrame {
    private HospitalManager hospital = new HospitalManager();
    private Ui.Table departments = new Ui.Table("ID", "Department", "Status");
    private Ui.Table specialties = new Ui.Table("ID", "Specialty", "Department ID");
    private Ui.Table assessments = new Ui.Table("ID", "Assessment", "Unit", "Normal up to", "Borderline up to", "Status");

    public ManagerWindow() {
        departments.reload = () -> {
            for (Row d : hospital.getAllDepartments()) {
                departments.row(d.text("departmentID"), d.text("departmentName"), d.text("status"));
            }
        };
        specialties.reload = () -> {
            for (Row s : hospital.getAllSpecialties()) {
                specialties.row(s.text("specialtyID"), s.text("specialtyName"), s.text("departmentID"));
            }
        };
        assessments.reload = () -> {
            for (Row a : hospital.getAllAssessmentTypes()) {
                assessments.row(a.text("typeID"), a.text("typeName"), a.text("unit"), a.number("normalMax"), a.number("borderlineMax"), a.text("status"));
            }
        };
        departments.action("Add", () -> department(null));
        departments.action("Edit", () -> department(hospital.getDepartmentByID(departments.selectedID())));
        specialties.action("Add", () -> specialty(null));
        specialties.action("Edit", () -> specialty(hospital.getSpecialtyByID(specialties.selectedID())));
        assessments.action("Add", () -> assessment(null));
        assessments.action("Edit", () -> assessment(hospital.getAssessmentTypeByID(assessments.selectedID())));
        JTabbedPane tabs = new JTabbedPane();
        tabs.add("Departments", departments); tabs.add("Specialties", specialties); tabs.add("Assessment Types", assessments);
        departments.refresh(); specialties.refresh(); assessments.refresh();
        Ui.open(this, "Clinical Setup", tabs);
    }

    private void department(Row old) {
        Ui.Form f = new Ui.Form();
        JTextField name = f.field("Department", old == null ? "" : old.text("departmentName"));
        JComboBox<String> status = f.choice("Status", "ACTIVE", "INACTIVE");
        if (old != null) status.setSelectedItem(old.text("status"));
        f.save(this, "Department", () -> {
            String id = old == null ? hospital.generateDepartmentID() : old.text("departmentID");
            String value = Ui.required(name, "Department name");
            Ui.require(!hospital.isDepartmentNameTaken(value, id), "Department name already exists.");
            Row d = new Row("departmentID,departmentName,status", id, value, Ui.selected(status));
            Ui.require(old == null ? hospital.addDepartment(d) : hospital.updateDepartment(d), "Could not save department.");
        });
        departments.refresh();
    }

    private void specialty(Row old) {
        Ui.Form f = new Ui.Form();
        JTextField name = f.field("Specialty", old == null ? "" : old.text("specialtyName"));
        JComboBox<String> department = f.choice("Department");
        for (Row d : hospital.getAllDepartments()) department.addItem(d.text("departmentID") + " - " + d.text("departmentName"));
        if (old != null) Ui.selectID(department, old.text("departmentID"));
        f.save(this, "Specialty", () -> {
            String id = old == null ? hospital.generateSpecialtyID() : old.text("specialtyID");
            String value = Ui.required(name, "Specialty name");
            Ui.require(!hospital.isSpecialtyNameTaken(value, id), "Specialty name already exists.");
            Row s = new Row("specialtyID,specialtyName,departmentID", id, value, Ui.id(department));
            Ui.require(old == null ? hospital.addSpecialty(s) : hospital.updateSpecialty(s), "Could not save specialty.");
        });
        specialties.refresh();
    }

    private void assessment(Row old) {
        Ui.Form f = new Ui.Form();
        JTextField name = f.field("Assessment", old == null ? "" : old.text("typeName"));
        JTextField unit = f.field("Unit", old == null ? "" : old.text("unit"));
        JTextField normal = f.field("Normal up to", old == null ? "" : "" + old.number("normalMax"));
        JTextField borderline = f.field("Borderline up to", old == null ? "" : "" + old.number("borderlineMax"));
        JComboBox<String> status = f.choice("Status", "ACTIVE", "INACTIVE");
        if (old != null) status.setSelectedItem(old.text("status"));
        f.save(this, "Assessment Type", () -> {
            double first = Ui.number(normal, "Normal limit", 0, 1000000);
            double second = Ui.number(borderline, "Borderline limit", 0, 1000000);
            Ui.require(first < second, "Borderline limit must exceed normal limit.");
            String id = old == null ? hospital.generateAssessmentTypeID() : old.text("typeID");
            String value = Ui.required(name, "Assessment name");
            Ui.require(!hospital.isAssessmentTypeNameTaken(value, id), "Assessment name already exists.");
            Row a = new Row("typeID,typeName,unit,normalMax,borderlineMax,status", id, value, Ui.required(unit, "Unit"), first, second, Ui.selected(status));
            Ui.require(old == null ? hospital.addAssessmentType(a) : hospital.updateAssessmentType(a), "Could not save assessment type.");
        });
        assessments.refresh();
    }

    public static void report(Component owner, User user) {
        String type = (String) JOptionPane.showInputDialog(owner, "Choose report", "Reports", JOptionPane.PLAIN_MESSAGE,
                null, new String[]{FinanceManager.HOSPITAL_METRICS, FinanceManager.REVENUE}, FinanceManager.HOSPITAL_METRICS);
        if (type != null) {
            String report = new FinanceManager().createReport(type, user.getUserID());
            Ui.showText(owner, type, report);
        }
    }
}
