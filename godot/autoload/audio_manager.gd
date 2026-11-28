extends Node
## Centralized AudioManager preventing duplicate/leaked MediaPlayers (fixing Java EndingScreen bug).

const BGM_DEFAULT_PATH := "res://assets/audio/Sand_Between_Toes.mp3"
const SFX_FIREWORK_PATH := "res://assets/audio/Firework.wav"

var _bgm_player: AudioStreamPlayer
var _sfx_players: Array[AudioStreamPlayer] = []
var _sfx_cache: Dictionary = {}
var _current_bgm_path: String = ""
var _muted: bool = false
var _bgm_volume_db: float = -10.0
var _sfx_volume_db: float = -4.0


func _ready() -> void:
	_bgm_player = AudioStreamPlayer.new()
	_bgm_player.name = "BGMPlayer"
	_bgm_player.volume_db = _bgm_volume_db
	_bgm_player.finished.connect(_on_bgm_finished)
	add_child(_bgm_player)

	for i in range(6):
		var p := AudioStreamPlayer.new()
		p.name = "SFXPlayer_%d" % i
		p.volume_db = _sfx_volume_db
		add_child(p)
		_sfx_players.append(p)


func play_bgm(path: String = BGM_DEFAULT_PATH) -> void:
	if _muted:
		_current_bgm_path = path
		return
	if _current_bgm_path == path and _bgm_player.playing:
		return
	if not ResourceLoader.exists(path):
		return
	var stream := ResourceLoader.load(path) as AudioStream
	if stream == null:
		return
	_current_bgm_path = path
	_bgm_player.stream = stream
	_bgm_player.volume_db = _bgm_volume_db
	_bgm_player.play()


func stop_bgm() -> void:
	_bgm_player.stop()
	_current_bgm_path = ""


func play_sfx(path: String, volume_offset_db: float = 0.0, pitch_scale: float = 1.0) -> void:
	if _muted:
		return
	var stream: AudioStream = _sfx_cache.get(path)
	if stream == null:
		if not ResourceLoader.exists(path):
			return
		stream = ResourceLoader.load(path) as AudioStream
		if stream == null:
			return
		_sfx_cache[path] = stream

	for p in _sfx_players:
		if not p.playing:
			p.stream = stream
			p.volume_db = _sfx_volume_db + volume_offset_db
			p.pitch_scale = pitch_scale
			p.play()
			return


func play_firework_sfx() -> void:
	play_sfx(SFX_FIREWORK_PATH, -2.0, randf_range(0.92, 1.08))


func set_muted(muted: bool) -> void:
	_muted = muted
	if _muted:
		_bgm_player.stop()
		for p in _sfx_players:
			p.stop()
	elif not _current_bgm_path.is_empty():
		var target := _current_bgm_path
		_current_bgm_path = ""
		play_bgm(target)


func is_muted() -> bool:
	return _muted


func _on_bgm_finished() -> void:
	if not _muted and not _current_bgm_path.is_empty() and _bgm_player.stream != null:
		_bgm_player.play()
