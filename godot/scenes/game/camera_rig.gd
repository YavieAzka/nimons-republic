class_name ClayCameraRig
extends Node3D
## Architectural telephoto orbital camera rig with dynamic Tilt-Shift Depth of Field (DOF),
## recreating the exact miniature plaster photography feel of the reference image.

@export var min_distance: float = 6.8
@export var max_distance: float = 17.5
@export var default_distance: float = 12.6
@export var min_pitch_deg: float = -68.0
@export var max_pitch_deg: float = -28.0
@export var default_pitch_deg: float = -48.0
@export var default_yaw_deg: float = 28.0
@export var pan_bounds_radius: float = 4.6
@export var pan_speed: float = 5.5
@export var orbit_sensitivity: float = 0.28
@export var zoom_step: float = 0.95
@export var smooth_factor: float = 9.0
@export var auto_turntable_speed_deg: float = 0.0 # Non-zero for Main Menu 3D diorama background!

var camera: Camera3D
var camera_attributes: CameraAttributesPractical

var _target_pos: Vector3 = Vector3.ZERO
var _target_yaw: float
var _target_pitch: float
var _target_distance: float

var _current_yaw: float
var _current_pitch: float
var _current_distance: float
var _is_orbiting: bool = false
var _dof_enabled: bool = true
var input_enabled: bool = true


func _ready() -> void:
	_target_yaw = default_yaw_deg
	_target_pitch = default_pitch_deg
	_target_distance = default_distance
	_current_yaw = _target_yaw
	_current_pitch = _target_pitch
	_current_distance = _target_distance

	camera = Camera3D.new()
	camera.name = "TiltShiftCamera"
	camera.fov = 30.0 # Narrow telephoto lens = crisp miniature scale!
	camera.near = 0.2
	camera.far = 90.0

	camera_attributes = CameraAttributesPractical.new()
	camera_attributes.dof_blur_far_enabled = _dof_enabled
	camera_attributes.dof_blur_near_enabled = _dof_enabled
	camera_attributes.dof_blur_amount = 0.075
	camera_attributes.dof_blur_far_transition = 5.5
	camera_attributes.dof_blur_near_transition = 3.5
	camera.attributes = camera_attributes

	add_child(camera)
	_apply_transform()


func set_dof_enabled(enabled: bool) -> void:
	_dof_enabled = enabled
	if camera_attributes != null:
		camera_attributes.dof_blur_far_enabled = enabled
		camera_attributes.dof_blur_near_enabled = enabled


func is_dof_enabled() -> bool:
	return _dof_enabled


func focus_world_position(world_pos: Vector3) -> void:
	_target_pos = Vector3(world_pos.x, 0.0, world_pos.z)
	if _target_pos.length() > pan_bounds_radius:
		_target_pos = _target_pos.normalized() * pan_bounds_radius


func reset_view() -> void:
	_target_pos = Vector3.ZERO
	_target_yaw = default_yaw_deg
	_target_pitch = default_pitch_deg
	_target_distance = default_distance


func _unhandled_input(event: InputEvent) -> void:
	if not input_enabled:
		return
	if event is InputEventMouseButton:
		var mb := event as InputEventMouseButton
		if mb.button_index == MOUSE_BUTTON_RIGHT or mb.button_index == MOUSE_BUTTON_MIDDLE:
			_is_orbiting = mb.pressed
		elif mb.button_index == MOUSE_BUTTON_WHEEL_UP and mb.pressed:
			_target_distance = clampf(_target_distance - zoom_step, min_distance, max_distance)
		elif mb.button_index == MOUSE_BUTTON_WHEEL_DOWN and mb.pressed:
			_target_distance = clampf(_target_distance + zoom_step, min_distance, max_distance)
	elif event is InputEventMouseMotion and _is_orbiting:
		var mm := event as InputEventMouseMotion
		_target_yaw -= mm.relative.x * orbit_sensitivity
		_target_pitch = clampf(_target_pitch - mm.relative.y * orbit_sensitivity, min_pitch_deg, max_pitch_deg)


func _process(delta: float) -> void:
	if absf(auto_turntable_speed_deg) > 0.001:
		_target_yaw += auto_turntable_speed_deg * delta

	if input_enabled:
		var move_dir := Vector2.ZERO
		if Input.is_action_pressed("camera_pan_forward"):
			move_dir.y -= 1.0
		if Input.is_action_pressed("camera_pan_back"):
			move_dir.y += 1.0
		if Input.is_action_pressed("camera_pan_left"):
			move_dir.x -= 1.0
		if Input.is_action_pressed("camera_pan_right"):
			move_dir.x += 1.0
		if move_dir.length_squared() > 0.0:
			move_dir = move_dir.normalized()
			var yaw_rad := deg_to_rad(_current_yaw)
			var forward := Vector3(-sin(yaw_rad), 0.0, -cos(yaw_rad))
			var right := Vector3(cos(yaw_rad), 0.0, -sin(yaw_rad))
			_target_pos += (right * move_dir.x - forward * move_dir.y) * pan_speed * delta
			if _target_pos.length() > pan_bounds_radius:
				_target_pos = _target_pos.normalized() * pan_bounds_radius

	var t := clampf(delta * smooth_factor, 0.0, 1.0)
	position = position.lerp(_target_pos, t)
	_current_yaw = lerpf(_current_yaw, _target_yaw, t)
	_current_pitch = lerpf(_current_pitch, _target_pitch, t)
	_current_distance = lerpf(_current_distance, _target_distance, t)
	_apply_transform()


func _apply_transform() -> void:
	var yaw_rad := deg_to_rad(_current_yaw)
	var pitch_rad := deg_to_rad(_current_pitch)
	var horiz := cos(pitch_rad) * _current_distance
	var vert := -sin(pitch_rad) * _current_distance
	camera.position = Vector3(sin(yaw_rad) * horiz, vert, cos(yaw_rad) * horiz)
	camera.look_at(global_position, Vector3.UP)

	# Keep focal plane locked sharply onto the board center for Tilt-Shift miniature bokeh
	if camera_attributes != null and _dof_enabled:
		camera_attributes.dof_blur_far_distance = _current_distance + 2.5
		camera_attributes.dof_blur_near_distance = maxf(1.2, _current_distance - 2.6)
