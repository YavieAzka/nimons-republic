class_name ClayUI
extends RefCounted
## Minimalist Architectural Clay UI toolkit: porcelain-white floating cards, soft studio shadows,
## refined Inter typography, tactile button press-squish, and selective ceramic pigment accents.

const COL_SURFACE := Color("#FAF8F4")       # Pure porcelain clay card
const COL_SURFACE_ALT := Color("#F1EDE5")   # Subtle recessed clay well
const COL_BORDER := Color("#E2DBD0")        # Delicate plaster seam
const COL_BORDER_STRONG := Color("#CFC6B8")
const COL_TEXT_DARK := Color("#2B2622")     # Warm charcoal ink
const COL_TEXT_MUTED := Color("#746C63")    # Soft stone grey
const COL_SHADOW := Color(0.14, 0.11, 0.08, 0.14)
const COL_BACKDROP := Color(0.16, 0.14, 0.12, 0.42)
const COL_ACCENT_DARK := Color("#2F2A26")
const COL_DANGER := Color("#C94A44")
const COL_SUCCESS := Color("#4B8F56")

static var _font_reg: Font = null
static var _font_med: Font = null
static var _font_semi: Font = null
static var _font_bold: Font = null


static func font(weight: String = "regular") -> Font:
	if _font_reg == null:
		_font_reg = _load_font("res://assets/fonts/Inter_18pt-Regular.ttf")
		_font_med = _load_font("res://assets/fonts/Inter_18pt-Medium.ttf")
		_font_semi = _load_font("res://assets/fonts/Inter_18pt-SemiBold.ttf")
		_font_bold = _load_font("res://assets/fonts/Inter_18pt-Bold.ttf")
	match weight:
		"bold":
			return _font_bold
		"semibold":
			return _font_semi
		"medium":
			return _font_med
		_:
			return _font_reg


static func _load_font(path: String) -> Font:
	if ResourceLoader.exists(path):
		var f := ResourceLoader.load(path) as Font
		if f != null:
			return f
	return ThemeDB.fallback_font


static func make_panel_style(
	bg: Color = COL_SURFACE,
	radius: int = 16,
	border_col: Color = COL_BORDER,
	border_w: int = 1,
	shadow_size: int = 14,
	pad_x: int = 14,
	pad_y: int = 10
) -> StyleBoxFlat:
	var sb := StyleBoxFlat.new()
	sb.bg_color = bg
	sb.corner_radius_top_left = radius
	sb.corner_radius_top_right = radius
	sb.corner_radius_bottom_right = radius
	sb.corner_radius_bottom_left = radius
	sb.border_color = border_col
	sb.border_width_left = border_w
	sb.border_width_top = border_w
	sb.border_width_right = border_w
	sb.border_width_bottom = border_w
	sb.shadow_color = COL_SHADOW
	sb.shadow_size = shadow_size
	sb.shadow_offset = Vector2(0, 4) if shadow_size > 0 else Vector2.ZERO
	sb.content_margin_left = pad_x
	sb.content_margin_right = pad_x
	sb.content_margin_top = pad_y
	sb.content_margin_bottom = pad_y
	return sb


static func make_label(text: String, font_size: int = 14, weight: String = "regular", color: Color = COL_TEXT_DARK) -> Label:
	var lbl := Label.new()
	lbl.text = text
	lbl.add_theme_font_override("font", font(weight))
	lbl.add_theme_font_size_override("font_size", font_size)
	lbl.add_theme_color_override("font_color", color)
	return lbl


static func make_button(
	text: String,
	primary: bool = false,
	accent: Color = COL_ACCENT_DARK,
	min_size: Vector2 = Vector2(0, 38),
	font_size: int = 13
) -> Button:
	var btn := Button.new()
	btn.text = text
	btn.custom_minimum_size = min_size
	btn.focus_mode = Control.FOCUS_NONE
	btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	btn.add_theme_font_override("font", font("semibold"))
	btn.add_theme_font_size_override("font_size", font_size)

	var bg_normal := accent if primary else COL_SURFACE
	var bg_hover := accent.lightened(0.10) if primary else COL_SURFACE_ALT
	var bg_pressed := accent.darkened(0.12) if primary else Color("#E6E0D5")
	var bg_disabled := Color("#EAE5DC")
	var txt_col := Color("#FAF8F4") if primary else COL_TEXT_DARK
	var txt_dis := Color("#ABA398")
	var bdr := accent.darkened(0.08) if primary else COL_BORDER_STRONG

	btn.add_theme_color_override("font_color", txt_col)
	btn.add_theme_color_override("font_hover_color", txt_col)
	btn.add_theme_color_override("font_pressed_color", txt_col)
	btn.add_theme_color_override("font_disabled_color", txt_dis)

	btn.add_theme_stylebox_override("normal", make_panel_style(bg_normal, 12, bdr, 1, 6, 14, 8))
	btn.add_theme_stylebox_override("hover", make_panel_style(bg_hover, 12, bdr, 1, 8, 14, 8))
	btn.add_theme_stylebox_override("pressed", make_panel_style(bg_pressed, 12, bdr, 1, 2, 14, 8))
	btn.add_theme_stylebox_override("disabled", make_panel_style(bg_disabled, 12, COL_BORDER, 1, 0, 14, 8))

	return btn


static func make_color_dot(color: Color, diameter: int = 12) -> Panel:
	var dot := Panel.new()
	dot.custom_minimum_size = Vector2(diameter, diameter)
	dot.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	var sb := StyleBoxFlat.new()
	sb.bg_color = color
	sb.corner_radius_top_left = diameter
	sb.corner_radius_top_right = diameter
	sb.corner_radius_bottom_right = diameter
	sb.corner_radius_bottom_left = diameter
	sb.border_color = Color(1, 1, 1, 0.7)
	sb.border_width_left = 1
	sb.border_width_top = 1
	sb.border_width_right = 1
	sb.border_width_bottom = 1
	dot.add_theme_stylebox_override("panel", sb)
	return dot


static func make_divider(vertical: bool = false) -> Control:
	var line := ColorRect.new()
	line.color = COL_BORDER
	if vertical:
		line.custom_minimum_size = Vector2(1, 24)
		line.size_flags_vertical = Control.SIZE_EXPAND_FILL
	else:
		line.custom_minimum_size = Vector2(24, 1)
		line.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	return line


static func make_resource_badge(res: int, count: int, compact: bool = false) -> PanelContainer:
	var card := PanelContainer.new()
	card.add_theme_stylebox_override(
		"panel",
		make_panel_style(COL_SURFACE_ALT, 12, COL_BORDER, 1, 0, 10 if not compact else 8, 6 if not compact else 4)
	)
	var vb := VBoxContainer.new()
	vb.alignment = BoxContainer.ALIGNMENT_CENTER
	vb.add_theme_constant_override("separation", 2)
	card.add_child(vb)

	var top := HBoxContainer.new()
	top.alignment = BoxContainer.ALIGNMENT_CENTER
	top.add_theme_constant_override("separation", 5)
	top.add_child(make_color_dot(BananaEnums.resource_accent_color(res), 9))
	top.add_child(make_label(BananaEnums.resource_display_name(res).to_upper(), 10 if compact else 11, "semibold", COL_TEXT_MUTED))
	vb.add_child(top)

	var cnt_lbl := make_label(str(count), 15 if compact else 17, "bold", COL_TEXT_DARK)
	cnt_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	cnt_lbl.name = "CountLabel"
	vb.add_child(cnt_lbl)

	return card


static func animate_pop_in(node: Control) -> void:
	node.modulate.a = 0.0
	node.scale = Vector2(0.94, 0.94)
	node.pivot_offset = node.size * 0.5
	var tw := node.create_tween().set_parallel(true)
	tw.tween_property(node, "modulate:a", 1.0, 0.18).set_trans(Tween.TRANS_SINE)
	tw.tween_property(node, "scale", Vector2.ONE, 0.22).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
