class_name CardData
extends RefCounted
## Pure data representation of one Experiment Card (built-in or mod-loaded).

static var _next_uid: int = 1

var uid: int
var card_type: int # BananaEnums.CardType
var card_name: String
var description: String
var custom_script_path: String = ""
var revealed: bool = false


func _init(
	p_type: int = BananaEnums.CardType.KNIGHT,
	p_name: String = "",
	p_desc: String = "",
	p_uid: int = -1,
	p_custom_script_path: String = ""
) -> void:
	if p_uid >= 0:
		uid = p_uid
		_next_uid = maxi(_next_uid, p_uid + 1)
	else:
		uid = _next_uid
		_next_uid += 1
	card_type = p_type
	card_name = p_name if not p_name.is_empty() else BananaEnums.card_display_name(p_type)
	description = p_desc if not p_desc.is_empty() else BananaEnums.card_description(p_type)
	custom_script_path = p_custom_script_path


func is_victory_point() -> bool:
	return card_type == BananaEnums.CardType.VICTORY_POINT


func to_dict() -> Dictionary:
	return {
		"uid": uid,
		"card_type": card_type,
		"card_name": card_name,
		"description": description,
		"custom_script_path": custom_script_path,
		"revealed": revealed,
	}


static func from_dict(d: Dictionary) -> CardData:
	var c := CardData.new(
		int(d.get("card_type", BananaEnums.CardType.KNIGHT)),
		String(d.get("card_name", "")),
		String(d.get("description", "")),
		int(d.get("uid", -1)),
		String(d.get("custom_script_path", ""))
	)
	c.revealed = bool(d.get("revealed", false))
	return c
