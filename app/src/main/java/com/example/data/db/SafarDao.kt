package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SafarDao {

    // Config
    @Query("SELECT * FROM app_config WHERE id = 1")
    fun observeConfig(): Flow<AppConfigEntity?>

    @Query("SELECT * FROM app_config WHERE id = 1")
    suspend fun getConfigOnce(): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: AppConfigEntity)

    // Drivers
    @Query("SELECT * FROM drivers ORDER BY isApproved DESC, isBlocked ASC, rating DESC")
    fun observeDrivers(): Flow<List<DriverEntity>>

    @Query("SELECT * FROM drivers WHERE id = :id")
    suspend fun getDriverById(id: Long): DriverEntity?

    @Query("SELECT COUNT(*) FROM drivers")
    suspend fun countDrivers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDriver(driver: DriverEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrivers(drivers: List<DriverEntity>)

    @Update
    suspend fun updateDriver(driver: DriverEntity)

    @Query("UPDATE drivers SET isOnline = :online WHERE id = :driverId")
    suspend fun setDriverOnline(driverId: Long, online: Boolean)

    @Query("UPDATE drivers SET isApproved = :approved, isBlocked = :blocked WHERE id = :driverId")
    suspend fun setDriverApproval(driverId: Long, approved: Boolean, blocked: Boolean)

    // Rides
    @Query("SELECT * FROM rides ORDER BY createdAt DESC")
    fun observeAllRides(): Flow<List<RideRequestEntity>>

    @Query("SELECT * FROM rides WHERE status = 'OPEN' ORDER BY createdAt DESC")
    fun observeOpenRides(): Flow<List<RideRequestEntity>>

    @Query("SELECT * FROM rides WHERE id = :rideId")
    suspend fun getRideById(rideId: Long): RideRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRide(ride: RideRequestEntity): Long

    @Update
    suspend fun updateRide(ride: RideRequestEntity)

    // Bids
    @Query("SELECT * FROM bids ORDER BY createdAt DESC")
    fun observeAllBids(): Flow<List<BidEntity>>

    @Query("SELECT * FROM bids WHERE rideId = :rideId ORDER BY offeredFarePkr ASC, etaMinutes ASC")
    fun observeBidsForRide(rideId: Long): Flow<List<BidEntity>>

    @Query("SELECT * FROM bids WHERE rideId = :rideId AND driverId = :driverId LIMIT 1")
    suspend fun getDriverBidForRide(rideId: Long, driverId: Long): BidEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBid(bid: BidEntity): Long

    @Query("UPDATE bids SET status = :status WHERE id = :bidId")
    suspend fun updateBidStatus(bidId: Long, status: String)

    @Query("UPDATE bids SET status = 'DECLINED' WHERE rideId = :rideId AND id != :acceptedBidId")
    suspend fun declineOtherBids(rideId: Long, acceptedBidId: Long)

    // Wallet transactions
    @Query("SELECT * FROM wallet_transactions WHERE driverId = :driverId ORDER BY timestamp DESC")
    fun observeTransactionsForDriver(driverId: Long): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM wallet_transactions ORDER BY timestamp DESC")
    fun observeAllTransactions(): Flow<List<WalletTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: WalletTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<WalletTransactionEntity>)

    // Ride chat messages
    @Query("SELECT * FROM ride_messages ORDER BY timestamp ASC")
    fun observeAllMessages(): Flow<List<RideMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: RideMessageEntity)
}
