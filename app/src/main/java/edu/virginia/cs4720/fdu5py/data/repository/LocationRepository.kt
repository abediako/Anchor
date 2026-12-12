
package edu.virginia.cs4720.fdu5py.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.tasks.await

data class LocationCheckResult(
    val distanceMeters: Float,
    val accuracyMeters: Float,
    val withinRadius: Boolean
)

class LocationRepository(
    private val context: Context
) {
    private val fusedClient =
        LocationServices.getFusedLocationProviderClient(context)

    suspend fun verifyLocation(
        target: GeoPoint,
        radiusMeters: Double
    ): LocationCheckResult {

        val permission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        )

        if (permission != PackageManager.PERMISSION_GRANTED) {
            throw IllegalStateException(
                "Precise location permission is required."
            )
        }

        val cancellation = CancellationTokenSource()

        val currentLocation = try {
            fusedClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancellation.token
            ).await()
        } finally {
            cancellation.cancel()
        } ?: throw IllegalStateException(
            "Unable to determine your current location."
        )

        val destination = Location("quest").apply {
            latitude = target.latitude
            longitude = target.longitude
        }

        val distance = currentLocation.distanceTo(destination)
        val accuracy = currentLocation.accuracy

        // Avoid confirming check-ins using very uncertain GPS fixes.
        val reliable = currentLocation.hasAccuracy() &&
                accuracy <= 50f

        return LocationCheckResult(
            distanceMeters = distance,
            accuracyMeters = accuracy,
            withinRadius = reliable &&
                    distance <= radiusMeters
        )
    }
}
