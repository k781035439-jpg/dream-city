package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.cloud.CloudDriver
import com.example.data.local.OrderEntity
import com.example.data.model.OrderStage
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File

private const val DEFAULT_SANA_LAT = 15.3694
private const val DEFAULT_SANA_LNG = 44.1910

private fun ensureOsmConfigured(context: Context) {
    val cfg = Configuration.getInstance()
    cfg.userAgentValue = context.packageName.ifBlank { "com.aistudio.dreamcity" }
    val basePath = File(context.cacheDir, "osmdroid").apply { mkdirs() }
    val tileCache = File(basePath, "tiles").apply { mkdirs() }
    cfg.osmdroidBasePath = basePath
    cfg.osmdroidTileCache = tileCache
}

private fun buildBadgePinDrawable(
    context: Context,
    label: String,
    bgColor: Int,
    strokeColor: Int = AndroidColor.WHITE,
    isDriver: Boolean = false
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = (if (isDriver) 11f else 10.5f) * density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val textW = textPaint.measureText(label)
    val circleSize = (if (isDriver) 32f else 28f) * density
    val pillH = 20f * density
    val pillW = maxOf(circleSize * 1.4f, textW + 14f * density)
    val width = (maxOf(pillW, circleSize) + 10f * density).toInt()
    val height = (circleSize + pillH + 14f * density).toInt()

    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = width / 2f

    // Shadow under circle
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(90, 0, 0, 0)
    }
    val cy = circleSize / 2f + 2f * density
    canvas.drawCircle(cx, cy + 2f * density, circleSize / 2f + 1.5f * density, shadowPaint)

    // Main pin circle
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = 2.4f * density
    }
    canvas.drawCircle(cx, cy, circleSize / 2f, bgPaint)
    canvas.drawCircle(cx, cy, circleSize / 2f, borderPaint)

    // Inner dot / symbol
    val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE }
    if (isDriver) {
        canvas.drawCircle(cx, cy, circleSize * 0.22f, innerPaint)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * density
        }
        canvas.drawCircle(cx, cy, circleSize * 0.34f, ring)
    } else {
        canvas.drawCircle(cx, cy, circleSize * 0.18f, innerPaint)
    }

    // Triangle pointer
    val path = android.graphics.Path().apply {
        moveTo(cx - 5f * density, cy + circleSize / 2f - 2f * density)
        lineTo(cx + 5f * density, cy + circleSize / 2f - 2f * density)
        lineTo(cx, cy + circleSize / 2f + 6f * density)
        close()
    }
    canvas.drawPath(path, bgPaint)

    // Compact rounded pill label below pointer
    val pillTop = cy + circleSize / 2f + 7f * density
    val rect = RectF(cx - pillW / 2f, pillTop, cx + pillW / 2f, pillTop + pillH)
    val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(232, 16, 24, 21)
    }
    val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bgColor
        style = Paint.Style.STROKE
        strokeWidth = 1.3f * density
    }
    canvas.drawRoundRect(rect, 10f * density, 10f * density, pillBg)
    canvas.drawRoundRect(rect, 10f * density, 10f * density, pillBorder)
    val textY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(label, cx, textY, textPaint)

    return BitmapDrawable(context.resources, bmp)
}

private fun fitPoints(map: MapView, points: List<GeoPoint>, defaultCenter: GeoPoint) {
    val valid = points.filter { it.latitude in -85.0..85.0 && it.longitude in -180.0..180.0 }
    when {
        valid.isEmpty() -> {
            map.controller.setZoom(14.0)
            map.controller.setCenter(defaultCenter)
        }
        valid.size == 1 -> {
            map.controller.setZoom(15.2)
            map.controller.setCenter(valid.first())
        }
        else -> {
            val minLat = valid.minOf { it.latitude }
            val maxLat = valid.maxOf { it.latitude }
            val minLng = valid.minOf { it.longitude }
            val maxLng = valid.maxOf { it.longitude }
            val spanLat = maxOf(maxLat - minLat, 0.008)
            val spanLng = maxOf(maxLng - minLng, 0.008)
            val box = BoundingBox(
                maxLat + spanLat * 0.35,
                maxLng + spanLng * 0.35,
                minLat - spanLat * 0.35,
                minLng - spanLng * 0.35
            )
            map.post {
                runCatching { map.zoomToBoundingBox(box, true, 72) }
                    .onFailure {
                        map.controller.setZoom(13.8)
                        map.controller.setCenter(
                            GeoPoint((minLat + maxLat) / 2.0, (minLng + maxLng) / 2.0)
                        )
                    }
            }
        }
    }
}

/**
 * Interactive OpenStreetMap delivery tracking map for the Customer OrderTrackingScreen.
 */
@Composable
fun OrderTrackingLiveMap(
    order: OrderEntity,
    storeLat: Double,
    storeLng: Double,
    etaMinutes: Int?,
    modifier: Modifier = Modifier,
    height: Dp = 270.dp
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
    var recenterTick by remember { mutableIntStateOf(0) }

    val restaurantPoint = remember(storeLat, storeLng) {
        GeoPoint(
            storeLat.takeIf { it != 0.0 } ?: DEFAULT_SANA_LAT,
            storeLng.takeIf { it != 0.0 } ?: DEFAULT_SANA_LNG
        )
    }
    val customerPoint = remember(order.latitude, order.longitude, restaurantPoint) {
        if (order.latitude != null && order.longitude != null && order.latitude != 0.0 && order.longitude != 0.0) {
            GeoPoint(order.latitude, order.longitude)
        } else null
    }
    val driverPoint = remember(order.driverLat, order.driverLng) {
        if (order.driverLat != null && order.driverLng != null && order.driverLat != 0.0 && order.driverLng != 0.0) {
            GeoPoint(order.driverLat, order.driverLng)
        } else null
    }

    val mapView = remember {
        ensureOsmConfigured(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 19.5
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(20.dp))
    ) {
        AndroidView(
            factory = { mapView },
            update = { map ->
                map.overlayManager.tilesOverlay.setColorFilter(
                    if (isDark) TilesOverlay.INVERT_COLORS else null
                )
                map.overlays.clear()

                // Route lines
                if (customerPoint != null) {
                    if (driverPoint != null) {
                        map.overlays.add(Polyline(map).apply {
                            setPoints(listOf(restaurantPoint, driverPoint))
                            outlinePaint.color = StatusSuccess.toArgb()
                            outlinePaint.strokeWidth = 9f
                            outlinePaint.strokeCap = Paint.Cap.ROUND
                        })
                        map.overlays.add(Polyline(map).apply {
                            setPoints(listOf(driverPoint, customerPoint))
                            outlinePaint.color = BrandOrange.toArgb()
                            outlinePaint.strokeWidth = 8f
                            outlinePaint.pathEffect = DashPathEffect(floatArrayOf(20f, 14f), 0f)
                        })
                    } else {
                        map.overlays.add(Polyline(map).apply {
                            setPoints(listOf(restaurantPoint, customerPoint))
                            outlinePaint.color = StatusInfo.toArgb()
                            outlinePaint.strokeWidth = 8f
                            outlinePaint.pathEffect = DashPathEffect(floatArrayOf(20f, 14f), 0f)
                        })
                    }
                }

                // Store Marker
                map.overlays.add(Marker(map).apply {
                    position = restaurantPoint
                    title = "مطاعم دريم سيتي"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    icon = buildBadgePinDrawable(context, "المطعم", BrandOrange.toArgb())
                })

                // Customer Marker
                customerPoint?.let { cp ->
                    map.overlays.add(Marker(map).apply {
                        position = cp
                        title = "موقع التوصيل"
                        snippet = order.address
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        icon = buildBadgePinDrawable(context, "موقعك", StatusSuccess.toArgb())
                    })
                }

                // Live Driver Marker
                driverPoint?.let { dp ->
                    map.overlays.add(Marker(map).apply {
                        position = dp
                        title = order.driverName.ifBlank { "السائق" }
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        icon = buildBadgePinDrawable(
                            context,
                            order.driverName.ifBlank { "السائق" },
                            StatusInfo.toArgb(),
                            isDriver = true
                        )
                    })
                }

                val focusPts = listOfNotNull(restaurantPoint, customerPoint, driverPoint)
                if (recenterTick >= 0) {
                    fitPoints(map, focusPts, restaurantPoint)
                }
                map.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Floating top status chip
        Surface(
            color = Color(0xD9101C17),
            border = BorderStroke(1.dp, Color(0x66FFC04D)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (driverPoint != null) StatusSuccess else BrandOrange)
                )
                Text(
                    text = when {
                        etaMinutes != null && driverPoint != null -> "مباشر • يصل خلال ~$etaMinutes د"
                        driverPoint != null -> "موقع السائق محدّث الآن"
                        order.driverName.isNotBlank() -> "بانتظار بث موقع ${order.driverName}"
                        else -> "بانتظار تعيين سائق"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Recenter floating button (48.dp touch target)
        Surface(
            onClick = {
                recenterTick++
                fitPoints(
                    mapView,
                    listOfNotNull(restaurantPoint, customerPoint, driverPoint),
                    restaurantPoint
                )
            },
            shape = CircleShape,
            color = Color(0xE6101C17),
            border = BorderStroke(1.dp, Color(0x88FFC04D)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.GpsFixed,
                    contentDescription = "توسيط الخريطة",
                    tint = Color(0xFFFFD88A),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Subtle legend chip at bottom-start
        Surface(
            color = Color(0xCC0D1713),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot("المطعم", BrandOrange)
                LegendDot("السائق", StatusInfo)
                LegendDot("موقعك", StatusSuccess)
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

private sealed class FleetSelection {
    data class OrderPin(val order: OrderEntity) : FleetSelection()
    data class DriverPin(
        val name: String,
        val phone: String,
        val lat: Double,
        val lng: Double,
        val activeOrders: List<OrderEntity>
    ) : FleetSelection()
}

/**
 * Interactive Fleet & Orders Live Tracking Map for the Cashier Operations Dashboard.
 * Shows restaurant headquarters, every active delivery order, and every driver sharing GPS.
 */
@Composable
fun CashierFleetLiveMap(
    activeOrders: List<OrderEntity>,
    cloudDrivers: List<CloudDriver>,
    storeLat: Double,
    storeLng: Double,
    onOpenOrderDetails: (OrderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
    var selected by remember { mutableStateOf<FleetSelection?>(null) }
    var recenterTick by remember { mutableIntStateOf(0) }

    val restaurantPoint = remember(storeLat, storeLng) {
        GeoPoint(
            storeLat.takeIf { it != 0.0 } ?: DEFAULT_SANA_LAT,
            storeLng.takeIf { it != 0.0 } ?: DEFAULT_SANA_LNG
        )
    }

    // Build combined live driver positions (from CloudDriver directory + latest active order driverLat/Lng)
    val liveDrivers = remember(cloudDrivers, activeOrders) {
        val map = LinkedHashMap<String, FleetSelection.DriverPin>()
        cloudDrivers.forEach { d ->
            if (d.lat != null && d.lng != null && d.lat != 0.0 && d.lng != 0.0) {
                val drvOrders = activeOrders.filter { it.driverName.trim() == d.name.trim() }
                map[d.name.trim()] = FleetSelection.DriverPin(
                    name = d.name.trim(),
                    phone = d.phone.trim(),
                    lat = d.lat,
                    lng = d.lng,
                    activeOrders = drvOrders
                )
            }
        }
        activeOrders.forEach { o ->
            val name = o.driverName.trim()
            if (name.isNotEmpty() && o.driverLat != null && o.driverLng != null && o.driverLat != 0.0 && o.driverLng != 0.0) {
                val phone = cloudDrivers.firstOrNull { it.name.trim() == name }?.phone.orEmpty()
                val drvOrders = activeOrders.filter { it.driverName.trim() == name }
                map[name] = FleetSelection.DriverPin(
                    name = name,
                    phone = phone,
                    lat = o.driverLat,
                    lng = o.driverLng,
                    activeOrders = drvOrders
                )
            }
        }
        map.values.toList()
    }

    val ordersWithCoords = remember(activeOrders) {
        activeOrders.filter { it.latitude != null && it.longitude != null && it.latitude != 0.0 && it.longitude != 0.0 }
    }

    val mapView = remember {
        ensureOsmConfigured(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 19.5
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Fleet Status Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FleetStatPill(
                icon = Icons.Rounded.DeliveryDining,
                text = "سائقون متصلون: ${liveDrivers.size}",
                color = StatusInfo,
                modifier = Modifier.weight(1f)
            )
            FleetStatPill(
                icon = Icons.Rounded.LocationOn,
                text = "طلبات بموقع: ${ordersWithCoords.size}/${activeOrders.size}",
                color = StatusSuccess,
                modifier = Modifier.weight(1f)
            )
        }

        // Interactive Fleet Map
        Card(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(410.dp)
            ) {
                AndroidView(
                    factory = { mapView },
                    update = { map ->
                        map.overlayManager.tilesOverlay.setColorFilter(
                            if (isDark) TilesOverlay.INVERT_COLORS else null
                        )
                        map.overlays.clear()

                        // Draw route lines connecting assigned live drivers to their orders
                        ordersWithCoords.forEach { order ->
                            val oPt = GeoPoint(order.latitude!!, order.longitude!!)
                            val assignedDriver = liveDrivers.firstOrNull { it.name == order.driverName.trim() }
                            if (assignedDriver != null) {
                                map.overlays.add(Polyline(map).apply {
                                    setPoints(listOf(GeoPoint(assignedDriver.lat, assignedDriver.lng), oPt))
                                    outlinePaint.color = StatusInfo.toArgb()
                                    outlinePaint.strokeWidth = 7f
                                    outlinePaint.pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
                                })
                            }
                        }

                        // Restaurant marker
                        map.overlays.add(Marker(map).apply {
                            position = restaurantPoint
                            title = "مطاعم دريم سيتي"
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            icon = buildBadgePinDrawable(context, "المطعم", BrandOrange.toArgb())
                        })

                        // Active Orders markers
                        ordersWithCoords.forEach { order ->
                            val st = OrderStage.fromKey(order.status)
                            val pinColor = when (st) {
                                OrderStage.NEW -> StatusDanger
                                OrderStage.RECEIVED -> BrandOrange
                                OrderStage.PREPARING -> StatusWarning
                                OrderStage.READY -> StatusSuccess
                                OrderStage.OUT -> StatusInfo
                                OrderStage.CLOSED -> StatusSuccess
                            }
                            map.overlays.add(Marker(map).apply {
                                position = GeoPoint(order.latitude!!, order.longitude!!)
                                title = "طلب #${order.orderNumber}"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                icon = buildBadgePinDrawable(context, "#${order.orderNumber}", pinColor.toArgb())
                                setOnMarkerClickListener { _, _ ->
                                    selected = FleetSelection.OrderPin(order)
                                    true
                                }
                            })
                        }

                        // Live Drivers markers
                        liveDrivers.forEach { drv ->
                            map.overlays.add(Marker(map).apply {
                                position = GeoPoint(drv.lat, drv.lng)
                                title = drv.name
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                icon = buildBadgePinDrawable(
                                    context,
                                    drv.name,
                                    StatusInfo.toArgb(),
                                    isDriver = true
                                )
                                setOnMarkerClickListener { _, _ ->
                                    selected = drv
                                    true
                                }
                            })
                        }

                        val allPts = buildList {
                            add(restaurantPoint)
                            ordersWithCoords.forEach { add(GeoPoint(it.latitude!!, it.longitude!!)) }
                            liveDrivers.forEach { add(GeoPoint(it.lat, it.lng)) }
                        }
                        if (recenterTick >= 0) {
                            fitPoints(map, allPts, restaurantPoint)
                        }
                        map.invalidate()
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Top legend overlay
                Surface(
                    color = Color(0xD9101C17),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot("المطعم", BrandOrange)
                        LegendDot("جديد", StatusDanger)
                        LegendDot("جاهز", StatusSuccess)
                        LegendDot("سائق", StatusInfo)
                    }
                }

                // Recenter All floating button (48.dp touch target)
                Surface(
                    onClick = {
                        recenterTick++
                        val allPts = buildList {
                            add(restaurantPoint)
                            ordersWithCoords.forEach { add(GeoPoint(it.latitude!!, it.longitude!!)) }
                            liveDrivers.forEach { add(GeoPoint(it.lat, it.lng)) }
                        }
                        fitPoints(mapView, allPts, restaurantPoint)
                    },
                    shape = CircleShape,
                    color = Color(0xE6101C17),
                    border = BorderStroke(1.dp, Color(0x88FFC04D)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "توسيط الكل",
                            tint = Color(0xFFFFD88A),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Empty notice if no GPS yet
                if (ordersWithCoords.isEmpty() && liveDrivers.isEmpty()) {
                    Surface(
                        color = Color(0xDF101C17),
                        border = BorderStroke(1.dp, Color(0x55FFC04D)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = BrandOrange)
                            Text(
                                text = "تظهر الطلبات والسائقون هنا فور مشاركة مواقعهم من تطبيق الزبون أو السائق.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }

                // Selected Order or Driver floating action card
                when (val sel = selected) {
                    is FleetSelection.OrderPin -> {
                        val o = sel.order
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(10.dp)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "طلب #${o.orderNumber} • ${o.customerName.ifBlank { "زبون توصيل" }}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${OrderStage.fromKey(o.status).labelAr}${if (o.driverName.isNotBlank()) " • السائق: ${o.driverName}" else " • بدون سائق"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { selected = null }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                                    }
                                }
                                if (o.address.isNotBlank()) {
                                    Text(
                                        text = o.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onOpenOrderDetails(o) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text("فتح الطلب")
                                    }
                                    OutlinedButton(
                                        onClick = { ExternalIntents.dialPhone(context, o.customerPhone) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Phone, contentDescription = "اتصال بالزبون", modifier = Modifier.size(18.dp))
                                    }
                                    OutlinedButton(
                                        onClick = { ExternalIntents.openMapDirections(context, o.latitude, o.longitude, o.address) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Map, contentDescription = "الاتجاهات", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    is FleetSelection.DriverPin -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                            border = BorderStroke(1.2.dp, StatusInfo),
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(10.dp)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(StatusInfo.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = StatusInfo)
                                        }
                                        Column {
                                            Text(sel.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "معه ${sel.activeOrders.size} طلب/طلبات نشطة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { selected = null }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (sel.phone.isNotBlank()) {
                                        Button(
                                            onClick = { ExternalIntents.dialPhone(context, sel.phone) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("اتصال بالسائق")
                                        }
                                    }
                                    sel.activeOrders.firstOrNull()?.let { firstOrder ->
                                        OutlinedButton(
                                            onClick = { onOpenOrderDetails(firstOrder) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("طلب #${firstOrder.orderNumber}")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    null -> {}
                }
            }
        }

        // Quick tap list of drivers & orders below map for easy access without hunting pins
        if (liveDrivers.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("السائقون على الخريطة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    liveDrivers.forEach { drv ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(StatusSuccess))
                                Column {
                                    Text(drv.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (drv.activeOrders.isEmpty()) "متاح للتحويل" else "يوصل ${drv.activeOrders.joinToString("، ") { "#${it.orderNumber}" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        selected = drv
                                        mapView.controller.animateTo(GeoPoint(drv.lat, drv.lng), 15.8, 450L)
                                    }
                                ) {
                                    Icon(Icons.Rounded.GpsFixed, contentDescription = "التركيز على ${drv.name}", tint = StatusInfo)
                                }
                                if (drv.phone.isNotBlank()) {
                                    IconButton(onClick = { ExternalIntents.dialPhone(context, drv.phone) }) {
                                        Icon(Icons.Rounded.Phone, contentDescription = "اتصال بـ ${drv.name}", tint = StatusSuccess)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FleetStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
        }
    }
}
