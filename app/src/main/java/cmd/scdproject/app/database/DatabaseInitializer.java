
package cmd.scdproject.app.database;

import android.content.Context;
import androidx.room.Room;

public class DatabaseInitializer {
    private static TransitDatabase instance;

    public static synchronized TransitDatabase getDatabase(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            TransitDatabase.class,
                            "karachi_transit_database"
                    )
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return instance;
    }
}
