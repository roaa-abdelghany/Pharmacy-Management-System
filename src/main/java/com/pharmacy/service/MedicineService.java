package com.pharmacy.service;
import com.pharmacy.model.*; import com.pharmacy.repository.*; import java.math.BigDecimal; import java.sql.SQLException; import java.time.LocalDate; import java.util.*;
public class MedicineService {
    private final MedicineRepository medicines; private final CategoryRepository categories;
    public MedicineService(){this(new MedicineRepository(),new CategoryRepository());}
    public MedicineService(MedicineRepository m,CategoryRepository c){medicines=m;categories=c;}
    public Medicine addMedicine(Medicine m)throws SQLException{validate(m,true);if(medicines.findByBarcode(m.getBarcode().trim()).isPresent())throw new IllegalArgumentException("Barcode already exists.");m.setName(m.getName().trim());m.setBarcode(m.getBarcode().trim());m.setActive(true);return medicines.save(m);}
    public boolean updateMedicine(Medicine m)throws SQLException{validate(m,false);Optional<Medicine> same=medicines.findByBarcode(m.getBarcode().trim());if(same.isPresent()&&same.get().getMedicineId()!=m.getMedicineId())throw new IllegalArgumentException("Barcode already belongs to another medicine.");if(medicines.findById(m.getMedicineId()).isEmpty())throw new IllegalArgumentException("Medicine not found.");return medicines.update(m);}
    public boolean deactivateMedicine(int id)throws SQLException{Medicine m=medicines.findById(id).orElseThrow(()->new IllegalArgumentException("Medicine not found."));m.setActive(false);return medicines.update(m);}
    public List<Medicine> getAllMedicines()throws SQLException{return medicines.findAll();}
    public List<Medicine> searchMedicines(String term)throws SQLException{return medicines.search(term);}
    public Optional<Medicine> findMedicineById(int id)throws SQLException{return medicines.findById(id);}
    public List<Category> getCategories()throws SQLException{return categories.findAll();}
    public Category addCategory(String name,String description)throws SQLException{if(name==null||name.isBlank())throw new IllegalArgumentException("Category name is required.");return categories.save(new Category(0,name.trim(),description));}
    public Category updateCategory(Category c)throws SQLException{if(c.getCategoryName()==null||c.getCategoryName().isBlank())throw new IllegalArgumentException("Category name is required.");if(!categories.update(c))throw new IllegalArgumentException("Category not found.");return c;}
    private void validate(Medicine m,boolean adding)throws SQLException{
        if(m==null)throw new IllegalArgumentException("Medicine is required.");if(m.getName()==null||m.getName().isBlank())throw new IllegalArgumentException("Medicine name is required.");if(m.getBarcode()==null||m.getBarcode().isBlank())throw new IllegalArgumentException("Barcode is required.");
        if(m.getPrice()==null||m.getPrice().compareTo(BigDecimal.ZERO)<0)throw new IllegalArgumentException("Price must be zero or greater.");if(adding&&m.getQuantity()<0)throw new IllegalArgumentException("Quantity cannot be negative.");if(m.getMinimumStockLevel()<0)throw new IllegalArgumentException("Minimum stock cannot be negative.");if(m.getExpiryDate()==null)throw new IllegalArgumentException("Expiry date is required.");if(categories.findById(m.getCategoryId()).isEmpty())throw new IllegalArgumentException("Select a valid category.");
    }
}
