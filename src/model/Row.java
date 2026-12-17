package model;

// A small record with named columns, used for catalogues and clinical readings.
// Example: new Row("departmentID,departmentName,status", "DEP001", "Cardiology", "ACTIVE").
public class Row {
    private final String[] columns;
    private final String[] values;

    public Row(String columnNames, Object... data) {
        columns = columnNames.split(",");
        if (columns.length != data.length) throw new IllegalArgumentException("Wrong number of record values.");
        values = new String[data.length];
        for (int i = 0; i < data.length; i++) {
            if (data[i] == null) throw new IllegalArgumentException("Record values cannot be null.");
            values[i] = data[i].toString();
        }
    }

    private int index(String column) {
        for (int i = 0; i < columns.length; i++) {
            if (columns[i].equals(column)) return i;
        }
        throw new IllegalArgumentException("Unknown column: " + column);
    }

    public String text(String column) { return values[index(column)]; }
    public double number(String column) { return Double.parseDouble(text(column)); }
    public int whole(String column) { return Integer.parseInt(text(column)); }

    public void set(String column, String value) {
        if (value == null) throw new IllegalArgumentException("Record values cannot be null.");
        values[index(column)] = value;
    }
}
