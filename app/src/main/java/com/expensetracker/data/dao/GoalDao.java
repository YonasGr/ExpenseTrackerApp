package com.expensetracker.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.expensetracker.data.entity.Goal;

import java.util.List;

@Dao
public interface GoalDao {

    @Insert
    long insert(Goal goal);

    @Query("SELECT * FROM goals WHERE userId = :userId ORDER BY createdAt, id")
    LiveData<List<Goal>> observeAll(long userId);

    @Query("UPDATE goals SET name = :name, targetAmount = :target "
            + "WHERE id = :id AND userId = :userId")
    int edit(long userId, long id, String name, double target);

    /** Adds {@code change} (negative to take money out) without ever going below zero. */
    @Query("UPDATE goals SET savedAmount = MAX(0, ROUND(savedAmount + :change, 2)) "
            + "WHERE id = :id AND userId = :userId")
    int changeSaved(long userId, long id, double change);

    @Query("DELETE FROM goals WHERE id = :id AND userId = :userId")
    int delete(long userId, long id);

    @Query("SELECT COUNT(*) FROM goals WHERE userId = :userId")
    int countForUser(long userId);
}
