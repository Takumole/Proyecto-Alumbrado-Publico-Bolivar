package vista;

import javax.swing.table.DefaultTableModel;

/**
 * Modelo de tabla no editable que declara el tipo de cada columna.
 * Declarar Double/Integer hace que el ordenamiento por clic en el encabezado
 * sea numérico (antes era alfabético porque las celdas eran texto).
 */
public class ModeloTablaSoloLectura extends DefaultTableModel {
    private static final long serialVersionUID = 1L;
    private final Class<?>[] tipos;

    public ModeloTablaSoloLectura(String[] columnas, Class<?>[] tipos) {
        super(columnas, 0);
        if (tipos.length != columnas.length) {
            throw new IllegalArgumentException("Debe haber un tipo por cada columna.");
        }
        this.tipos = tipos.clone();
    }

    @Override
    public boolean isCellEditable(int fila, int columna) {
        return false;
    }

    @Override
    public Class<?> getColumnClass(int columna) {
        return tipos[columna];
    }

    /** Vacía la tabla y la llena con las filas indicadas. */
    public void reemplazarFilas(java.util.List<Object[]> filas) {
        setRowCount(0);
        for (Object[] fila : filas) {
            addRow(fila);
        }
    }
}
