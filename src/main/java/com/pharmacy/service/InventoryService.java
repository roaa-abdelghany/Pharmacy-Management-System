package com.pharmacy.service;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.model.*;
import com.pharmacy.repository.*;
import java.sql.*; import java.time.LocalDate; import java.util.*;

/** Single stock gateway shared by Sales (Member 3), Purchases (Member 4), and Inventory UI. */
public class InventoryService {
    private final MedicineRepository medicines; private final StockAdjustmentRepository adjustments;
    public InventoryService(){this(new MedicineRepository(),new StockAdjustmentRepository());}
    public InventoryService(MedicineRepository m,StockAdjustmentRepository a){medicines=m;adjustments=a;}
    public int getAvailableStock(int medicineId)throws SQLException{return medicines.findById(medicineId).orElseThrow(()->new IllegalArgumentException("Medicine not found.")).getQuantity();}
    public Optional<Medicine> findMedicineById(int medicineId)throws SQLException{return medicines.findById(medicineId);}
    public List<Medicine> getAllStock()throws SQLException{return medicines.findAll();}
    public List<Medicine> getLowStockMedicines()throws SQLException{return medicines.findLowStock();}
    public List<Medicine> getExpiredMedicines()throws SQLException{return medicines.findExpired(LocalDate.now());}
    public List<Medicine> getSoonToExpireMedicines(int days)throws SQLException{if(days<0)throw new IllegalArgumentException("Days cannot be negative.");return medicines.findExpiringWithin(LocalDate.now(),days);}
    public List<StockAdjustment> getAdjustmentHistory(int medicineId)throws SQLException{return adjustments.findByMedicineId(medicineId);}
    public void adjustStock(int medicineId,int quantityChange,String reason,int userId)throws SQLException{if(quantityChange==0)throw new IllegalArgumentException("Stock adjustment cannot be zero.");if(reason==null||reason.isBlank())throw new IllegalArgumentException("Adjustment reason is required.");changeStock(medicineId,quantityChange,reason,userId);}
    /** Called by Member 3 inside successful sale flow; decrements stock and writes audit history atomically. */
    public void decreaseStockForSale(int medicineId,int quantity,int userId)throws SQLException{if(quantity<=0)throw new IllegalArgumentException("Sale quantity must be positive.");changeStock(medicineId,-quantity,"SALE",userId);}
    /** Transaction-aware overload: caller owns commit/rollback; use this when saving sale/payment/stock atomically. */
    public void decreaseStockForSale(Connection connection,int medicineId,int quantity,int userId)throws SQLException{if(quantity<=0)throw new IllegalArgumentException("Sale quantity must be positive.");changeStock(connection,medicineId,-quantity,"SALE",userId);}
    /** Called by Member 4 only when a purchase transitions to RECEIVED. */
    public void increaseStockFromPurchase(int medicineId,int quantity,int userId)throws SQLException{if(quantity<=0)throw new IllegalArgumentException("Received quantity must be positive.");changeStock(medicineId,quantity,"PURCHASE_RECEIVED",userId);}
    /** Transaction-aware overload: caller owns commit/rollback and should call it only once on receipt. */
    public void increaseStockFromPurchase(Connection connection,int medicineId,int quantity,int userId)throws SQLException{if(quantity<=0)throw new IllegalArgumentException("Received quantity must be positive.");changeStock(connection,medicineId,quantity,"PURCHASE_RECEIVED",userId);}
    private void changeStock(int id,int delta,String reason,int userId)throws SQLException{
        if(userId<=0)throw new IllegalArgumentException("A valid logged-in user is required for stock audit.");
        try(Connection c=DatabaseConnection.getConnection()){
            c.setAutoCommit(false);
            try{changeStock(c,id,delta,reason,userId);c.commit();}
            catch(Exception e){c.rollback();if(e instanceof SQLException se)throw se;if(e instanceof RuntimeException re)throw re;throw new SQLException(e);}
        }
    }
    /** Applies stock update and audit record on the supplied connection without committing it. */
    private void changeStock(Connection c,int id,int delta,String reason,int userId)throws SQLException{
        if(userId<=0)throw new IllegalArgumentException("A valid logged-in user is required for stock audit.");
        int current;
        try(PreparedStatement p=c.prepareStatement("SELECT quantity FROM medicines WHERE medicine_id=? AND is_active=1")){p.setInt(1,id);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Active medicine not found.");current=r.getInt(1);}}
        long next=(long)current+delta;if(next<0)throw new IllegalArgumentException("Insufficient stock. Available: "+current);
        try(PreparedStatement p=c.prepareStatement("UPDATE medicines SET quantity=? WHERE medicine_id=?")){p.setInt(1,(int)next);p.setInt(2,id);if(p.executeUpdate()!=1)throw new SQLException("Stock update failed.");}
        adjustments.save(c,new StockAdjustment(0,id,null,delta,reason,userId));
    }
}
