package application.ipon.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class Goal(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val target: Long, val paused: Boolean = false)

@Entity(foreignKeys = [ForeignKey(entity = Goal::class, parentColumns = ["id"], childColumns = ["goalId"], onDelete = ForeignKey.CASCADE)], indices = [Index("goalId")])
data class Tx(@PrimaryKey(autoGenerate = true) val id: Long = 0, val goalId: Long, val amount: Long, val note: String, val day: Long)

@Dao
interface IponDao {
    @Query("SELECT * FROM Goal ORDER BY id DESC") fun goals(): Flow<List<Goal>>
    @Query("SELECT * FROM Tx ORDER BY day DESC, id DESC") fun txs(): Flow<List<Tx>>
    @Insert suspend fun add(goal: Goal)
    @Update suspend fun update(goal: Goal)
    @Delete suspend fun delete(goal: Goal)
    @Insert suspend fun add(tx: Tx)
    @Update suspend fun update(tx: Tx)
    @Delete suspend fun delete(tx: Tx)
    @Query("DELETE FROM Goal") suspend fun clear()
}

@Database(entities = [Goal::class, Tx::class], version = 1, exportSchema = false)
abstract class IponDb : RoomDatabase() {
    abstract fun dao(): IponDao
    companion object {
        @Volatile private var db: IponDb? = null
        fun get(c: Context) = db ?: synchronized(this) {
            db ?: Room.databaseBuilder(c.applicationContext, IponDb::class.java, "ipon.db").build().also { db = it }
        }
    }
}
