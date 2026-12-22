/*
 * Copyright 2026 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.maps.android.compose3d

import android.content.Context
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import com.google.android.gms.maps3d.GoogleMap3D
import com.google.android.gms.maps3d.Popover
import com.google.android.gms.maps3d.model.Camera
import com.google.android.gms.maps3d.model.CameraRestriction
import com.google.android.gms.maps3d.model.Marker
import com.google.android.gms.maps3d.model.Model
import com.google.android.gms.maps3d.model.Polygon
import com.google.android.gms.maps3d.model.Polyline
import com.google.android.gms.maps3d.model.popoverOptions

/**
 * Internal state holder for the Maps 3D Compose library.
 *
 * This class maintains the mapping between user-provided configuration keys and the
 * actual SDK objects created on the map. Since the SDK objects are largely immutable
 * or do not support property updates in place, this class recreates them when their
 * configuration changes.
 */
class Map3DState {
    private val markers = mutableMapOf<String, Pair<MarkerConfig, Marker>>()
    private val polylines = mutableMapOf<String, Pair<PolylineConfig, Polyline>>()
    private val polygons = mutableMapOf<String, Pair<PolygonConfig, Polygon>>()
    private val models = mutableMapOf<String, Pair<ModelConfig, Model>>()
    private val popovers = mutableMapOf<String, Pair<PopoverConfig, Popover>>()
    private var lastSyncedCamera: Camera? = null
    private var lastSyncedCameraRestriction: CameraRestriction? = null
    private var lastSyncedMapMode: Int? = null
    private var lastSyncedMapColorScheme: Int? = null
    var hasCalledOnMapReady: Boolean = false

    /**
     * Records the initial [camera], [mapMode], and [mapColorScheme] configured at
     * [com.google.android.gms.maps3d.Map3DView] creation so that subsequent recompositions
     * (e.g. toggling mapMode) do not redundantly re-apply the initial static camera over an
     * active camera flight.
     */
    fun initFromOptions(camera: Camera, mapMode: Int, mapColorScheme: Int? = null) {
        if (lastSyncedCamera == null) {
            lastSyncedCamera = camera
        }
        if (lastSyncedMapMode == null) {
            lastSyncedMapMode = mapMode
        }
        if (lastSyncedMapColorScheme == null && mapColorScheme != null) {
            lastSyncedMapColorScheme = mapColorScheme
        }
    }

    /**
     * Synchronizes the camera on the map only when the target [camera] has changed.
     */
    fun syncCamera(map: GoogleMap3D, camera: Camera) {
        if (lastSyncedCamera != camera) {
            map.setCamera(camera)
            lastSyncedCamera = camera
        }
    }

    /**
     * Synchronizes the camera restriction on the map only when [restriction] has changed.
     */
    fun syncCameraRestriction(map: GoogleMap3D, restriction: CameraRestriction?) {
        if (lastSyncedCameraRestriction != restriction) {
            map.setCameraRestriction(restriction)
            lastSyncedCameraRestriction = restriction
        }
    }

    /**
     * Synchronizes the map mode only when [mapMode] has changed.
     */
    fun syncMapMode(map: GoogleMap3D, mapMode: Int) {
        if (lastSyncedMapMode != mapMode) {
            map.setMapMode(mapMode)
            lastSyncedMapMode = mapMode
        }
    }

    /**
     * Synchronizes the map color scheme only when [mapColorScheme] has changed.
     */
    fun syncMapColorScheme(map: GoogleMap3D, mapColorScheme: Int) {
        if (lastSyncedMapColorScheme != mapColorScheme) {
            map.setMapColorScheme(mapColorScheme)
            lastSyncedMapColorScheme = mapColorScheme
        }
    }

    /**
     * Synchronizes the markers on the map with the provided list of configurations.
     */
    fun syncMarkers(map: GoogleMap3D, markerConfigs: List<MarkerConfig>) {
        val keysToRemove = markers.keys.toMutableSet()

        markerConfigs.forEach { config ->
            keysToRemove.remove(config.key)
            val existing = markers[config.key]

            if (existing != null) {
                val (oldConfig, marker) = existing
                if (oldConfig != config) {
                    // Config changed, update by adding again with same ID!
                    val newMarker = createMarker(map, config, marker.id)
                    if (newMarker != null) {
                        markers[config.key] = Pair(config, newMarker)
                    }
                }
            } else {
                // New marker
                val newMarker = createMarker(map, config)
                if (newMarker != null) {
                    markers[config.key] = Pair(config, newMarker)
                }
            }
        }

        keysToRemove.forEach { key ->
            markers[key]?.second?.remove()
            markers.remove(key)
        }
    }

    private fun createMarker(
        map: GoogleMap3D,
        config: MarkerConfig,
        overrideId: String? = null,
    ): Marker? {
        val marker = map.addMarker(config.toMarkerOptions(overrideId))
        config.onClick?.let { callback ->
            marker?.setClickListener {
                callback(marker)
            }
        }
        return marker
    }

    /**
     * Synchronizes the polylines on the map with the provided list of configurations.
     */
    fun syncPolylines(map: GoogleMap3D, polylineConfigs: List<PolylineConfig>) {
        val keysToRemove = polylines.keys.toMutableSet()

        polylineConfigs.forEach { config ->
            keysToRemove.remove(config.key)
            val existing = polylines[config.key]

            if (existing != null) {
                val (oldConfig, polyline) = existing
                if (oldConfig != config) {
                    // Config changed, update by adding again with same ID!
                    val newPolyline = createPolyline(map, config, polyline.id)
                    polylines[config.key] = Pair(config, newPolyline)
                }
            } else {
                // New polyline
                val newPolyline = createPolyline(map, config)
                polylines[config.key] = Pair(config, newPolyline)
            }
        }

        keysToRemove.forEach { key ->
            polylines[key]?.second?.remove()
            polylines.remove(key)
        }
    }

    private fun createPolyline(
        map: GoogleMap3D,
        config: PolylineConfig,
        overrideId: String? = null,
    ): Polyline {
        val polyline = map.addPolyline(config.toPolylineOptions(overrideId))
        config.onClick?.let { callback ->
            polyline.setClickListener {
                callback(polyline)
            }
        }
        return polyline
    }

    /**
     * Synchronizes the polygons on the map with the provided list of configurations.
     */
    fun syncPolygons(map: GoogleMap3D, polygonConfigs: List<PolygonConfig>) {
        val keysToRemove = polygons.keys.toMutableSet()

        polygonConfigs.forEach { config ->
            keysToRemove.remove(config.key)
            val existing = polygons[config.key]

            if (existing != null) {
                val (oldConfig, polygon) = existing
                if (oldConfig != config) {
                    // Config changed, update by adding again with same ID!
                    val newPolygon = createPolygon(map, config, polygon.id)
                    polygons[config.key] = Pair(config, newPolygon)
                }
            } else {
                // New polygon
                val newPolygon = createPolygon(map, config)
                polygons[config.key] = Pair(config, newPolygon)
            }
        }

        keysToRemove.forEach { key ->
            polygons[key]?.second?.remove()
            polygons.remove(key)
        }
    }

    private fun createPolygon(
        map: GoogleMap3D,
        config: PolygonConfig,
        overrideId: String? = null,
    ): Polygon {
        val polygon = map.addPolygon(config.toPolygonOptions(overrideId))
        config.onClick?.let { callback ->
            polygon.setClickListener {
                callback(polygon)
            }
        }
        return polygon
    }

    /**
     * Synchronizes the 3D models on the map with the provided list of configurations.
     */
    fun syncModels(map: GoogleMap3D, modelConfigs: List<ModelConfig>) {
        val keysToRemove = models.keys.toMutableSet()

        modelConfigs.forEach { config ->
            keysToRemove.remove(config.key)
            val existing = models[config.key]

            if (existing != null) {
                val (oldConfig, model) = existing
                if (oldConfig != config) {
                    // Config changed.
                    // Note: We dynamically update the model's properties by adding it again
                    // with the same underlying ID (`model.id`). Under the hood, this acts as a safe,
                    // efficient upsert operation to the renderer.
                    val newModel = createModel(map, config, model.id)
                    models[config.key] = Pair(config, newModel)
                }
            } else {
                // New model
                val newModel = createModel(map, config)
                models[config.key] = Pair(config, newModel)
            }
        }

        keysToRemove.forEach { key ->
            models[key]?.second?.remove()
            models.remove(key)
        }
    }

    private fun createModel(
        map: GoogleMap3D,
        config: ModelConfig,
        overrideId: String? = null,
    ): Model {
        val model = map.addModel(config.toModelOptions(overrideId))
        config.onClick?.let { callback ->
            model.setClickListener {
                callback(model)
            }
        }
        return model
    }

    /**
     * Synchronizes the popovers on the map with the provided list of configurations.
     */
    fun syncPopovers(context: Context, map: GoogleMap3D, popoverConfigs: List<PopoverConfig>) {
        val keysToRemove = popovers.keys.toMutableSet()

        popoverConfigs.forEach { config ->
            keysToRemove.remove(config.key)
            val existing = popovers[config.key]

            if (existing != null) {
                val (oldConfig, popover) = existing
                if (oldConfig != config) {
                    // Config changed, recreate
                    popover.remove()
                    val newPopover = createPopover(context, map, config)
                    if (newPopover != null) {
                        popovers[config.key] = Pair(config, newPopover)
                    }
                }
            } else {
                // New popover
                val newPopover = createPopover(context, map, config)
                if (newPopover != null) {
                    popovers[config.key] = Pair(config, newPopover)
                }
            }
        }

        keysToRemove.forEach { key ->
            popovers[key]?.second?.remove()
            popovers.remove(key)
        }
    }

    private fun createPopover(context: Context, map: GoogleMap3D, config: PopoverConfig): Popover? {
        val marker = markers[config.positionAnchorKey]?.second ?: return null

        val composeView = ComposeView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            setContent {
                config.content()
            }
        }

        val popover = map.addPopover(
            popoverOptions {
                positionAnchor = marker
                altitudeMode = config.altitudeMode
                content = composeView
                autoCloseEnabled = config.autoCloseEnabled
                autoPanEnabled = config.autoPanEnabled
                config.anchorOffset?.let { anchorOffset = it }
                config.popoverStyle?.let { popoverStyle = it }
            },
        )

        // When PopoverManagerImpl first receives the anchor's DrawingState, popover.content is
        // still View.GONE (width = 0, height = 0), so its initial (x, y) is placed at the raw
        // anchor coordinates before ComposeView measures. Adjust (x, y) when layout size changes.
        popover.content.addOnLayoutChangeListener {
                view,
                left,
                top,
                right,
                bottom,
                oldLeft,
                oldTop,
                oldRight,
                oldBottom,
            ->
            val oldWidth = oldRight - oldLeft
            val oldHeight = oldBottom - oldTop
            val newWidth = right - left
            val newHeight = bottom - top
            if ((oldWidth != newWidth || oldHeight != newHeight) &&
                (view.x != 0f || view.y != 0f)
            ) {
                view.x -= (newWidth - oldWidth) / 2f
                view.y -= (newHeight - oldHeight).toFloat()
            }
        }

        if (config.startVisible) {
            popover.show()
        }
        config.onPopoverCreated?.invoke(popover)
        return popover
    }

    /**
     * Clears all state and removes all objects from the map.
     */
    fun clear() {
        markers.values.forEach { it.second.remove() }
        markers.clear()
        polylines.values.forEach { it.second.remove() }
        polylines.clear()
        polygons.values.forEach { it.second.remove() }
        polygons.clear()
        models.values.forEach { it.second.remove() }
        models.clear()
        popovers.values.forEach { it.second.remove() }
        popovers.clear()
        lastSyncedCamera = null
        lastSyncedCameraRestriction = null
        lastSyncedMapMode = null
        hasCalledOnMapReady = false
    }
}
