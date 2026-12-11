package com.smartexpense.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.smartexpense.models.PaymentMethod;
import java.util.List;

@Dao
public interface PaymentMethodDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertPaymentMethod(PaymentMethod method);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertDefaultPaymentMethods(List<PaymentMethod> methods);

    @Update
    int updatePaymentMethod(PaymentMethod method);

    @Query("DELETE FROM payment_methods WHERE id = :id AND is_default = 0")
    int deletePaymentMethod(long id);

    @Query("SELECT * FROM payment_methods ORDER BY is_default DESC, name ASC")
    List<PaymentMethod> getAllPaymentMethods();

    @Query("SELECT * FROM payment_methods WHERE is_enabled = 1 ORDER BY is_default DESC, name ASC")
    List<PaymentMethod> getEnabledPaymentMethods();

    @Query("SELECT COUNT(*) FROM payment_methods")
    int getPaymentMethodCount();
}
