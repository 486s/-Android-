package com.example.myapplication.model.local.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.example.myapplication.model.local.entity.UserEntity;

@Dao
public interface UserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertUser(UserEntity user);

    @Update
    void updateUser(UserEntity user);

    @Query("SELECT * FROM user WHERE account = :account AND password = :password LIMIT 1")
    UserEntity login(String account, String password);

    @Query("SELECT * FROM user ORDER BY loginTime DESC LIMIT 1")
    UserEntity getLastLoginUser();

    @Query("SELECT * FROM user WHERE account = :account LIMIT 1")
    UserEntity getUser(String account);

    // ========== 新增：重置所有用户的自动登录状态（推荐） ==========
    @Query("UPDATE user SET isAutoLogin = 0, loginTime = 0")
    void clearAutoLoginStatus();

}