extends Node3D

# Godot 4 mobile migration prototype. All geometry is procedural and lightweight;
# production photorealistic meshes/textures will replace these placeholders.
var camera: Camera3D
var ship: Node3D
var scouts: Array[Node3D] = []
var detached := false
var launching := false
var launch_time := 0.0
var velocity := Vector3.ZERO
var yaw := 0.0
var pitch := -0.12
var earth: MeshInstance3D
var status_label: Label
var earth_http: HTTPRequest

func _ready() -> void:
    _make_world()
    _make_ui()
    _load_earth_texture()

func _process(delta: float) -> void:
    if launching:
        launch_time += delta
        ship.position.y = minf(launch_time * 0.9, 18.0)
        camera.position = ship.position + Vector3(0, 3.2, 10.0)
        camera.look_at(ship.position, Vector3.UP)
        if launch_time > 18.0:
            launching = false
            status_label.text = "مدار زمین | پرواز آزاد"
    ship.position += velocity * delta
    camera.position = ship.position + Vector3(sin(yaw) * 10.0, 3.0 + pitch * 4.0, cos(yaw) * 10.0)
    camera.look_at(ship.position, Vector3.UP)
    for i in scouts.size():
        if detached:
            scouts[i].position = ship.position + Vector3((-1.0 if i == 0 else 1.0) * (2.0 + sin(Time.get_ticks_msec() * 0.001) * 0.25), 0.0, 0.0)
        else:
            scouts[i].position = ship.position + Vector3(-0.9 if i == 0 else 0.9, -0.2, 0.0)

func _unhandled_input(event: InputEvent) -> void:
    if event is InputEventScreenDrag:
        yaw -= event.relative.x * 0.004
        pitch = clampf(pitch - event.relative.y * 0.004, -0.8, 0.8)
        _steer()
    elif event is InputEventMouseMotion and Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT):
        yaw -= event.relative.x * 0.004
        pitch = clampf(pitch - event.relative.y * 0.004, -0.8, 0.8)
        _steer()

func _make_world() -> void:
    var world_env := WorldEnvironment.new()
    var env := Environment.new()
    env.background_mode = Environment.BG_SKY
    var sky := Sky.new()
    var sky_mat := ProceduralSkyMaterial.new()
    sky_mat.sky_top_color = Color(0.002, 0.006, 0.025)
    sky_mat.sky_horizon_color = Color(0.025, 0.045, 0.09)
    sky.sky_material = sky_mat
    env.sky = sky
    env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
    env.ambient_light_color = Color(0.22, 0.28, 0.42)
    env.ambient_light_energy = 0.45
    world_env.environment = env
    add_child(world_env)

    var sun := DirectionalLight3D.new()
    sun.rotation_degrees = Vector3(-28, -35, 0)
    sun.light_energy = 2.0
    add_child(sun)

    earth = _sphere("Earth", 9.0, Vector3(0, -11.0, -25), Color(0.04, 0.18, 0.48))
    earth.rotation_degrees = Vector3(12, 0, 0)

    _make_stars()

    ship = Node3D.new()
    ship.name = "Endurance"
    add_child(ship)
    _make_endurance(ship)
    for i in 2:
        var scout := Node3D.new()
        add_child(scout)
        _make_scout(scout)
        scouts.append(scout)

    camera = Camera3D.new()
    camera.position = Vector3(0, 3, 12)
    camera.fov = 62
    add_child(camera)
    camera.current = true
    camera.look_at(Vector3.ZERO, Vector3.UP)

func _make_stars() -> void:
    var rng := RandomNumberGenerator.new()
    rng.seed = 1907
    var mesh := SphereMesh.new()
    mesh.radius = 0.035
    mesh.height = 0.07
    var mat := StandardMaterial3D.new()
    mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    mat.albedo_color = Color(0.78, 0.86, 1.0)
    for i in 320:
        var star := MeshInstance3D.new()
        star.mesh = mesh
        star.material_override = mat
        star.position = Vector3(rng.randf_range(-48,48), rng.randf_range(-32,32), rng.randf_range(-58,-8))
        add_child(star)

func _make_endurance(root: Node3D) -> void:
    _part(root, Vector3(0,0,0), Vector3(0.34,0.34,2.1), Color(0.68,0.72,0.78), "Spine")
    _part(root, Vector3(0,0,-0.95), Vector3(0.48,0.48,0.62), Color(0.78,0.8,0.82), "Command Module")
    _part(root, Vector3(0,0,0.55), Vector3(0.62,0.62,0.48), Color(0.55,0.61,0.68), "Engine")
    var ring := MeshInstance3D.new()
    var torus := TorusMesh.new()
    torus.inner_radius = 1.05
    torus.outer_radius = 1.19
    ring.mesh = torus
    ring.rotation_degrees.x = 90
    ring.material_override = _material(Color(0.48,0.54,0.62), 0.65)
    root.add_child(ring)
    for i in 8:
        var a := TAU * float(i) / 8.0
        _part(root, Vector3(cos(a)*1.12, sin(a)*1.12, 0), Vector3(0.15,0.15,0.3), Color(0.72,0.75,0.79), "Habitat Module")

func _make_scout(root: Node3D) -> void:
    _part(root, Vector3.ZERO, Vector3(0.22,0.22,0.7), Color(0.74,0.79,0.84), "Ranger")
    _part(root, Vector3(0,0,-0.38), Vector3(0.18,0.18,0.18), Color(0.25,0.48,0.72), "Cockpit")

func _part(root: Node3D, pos: Vector3, scale_v: Vector3, color: Color, label: String) -> void:
    var node := MeshInstance3D.new()
    var mesh := SphereMesh.new()
    mesh.radius = 1.0
    mesh.height = 2.0
    node.mesh = mesh
    node.position = pos
    node.scale = scale_v
    node.name = label
    node.material_override = _material(color, 0.42)
    root.add_child(node)

func _sphere(label: String, radius: float, pos: Vector3, color: Color) -> MeshInstance3D:
    var node := MeshInstance3D.new()
    var mesh := SphereMesh.new()
    mesh.radius = radius
    mesh.height = radius * 2.0
    mesh.radial_segments = 48
    mesh.rings = 24
    node.mesh = mesh
    node.position = pos
    node.name = label
    node.material_override = _material(color, 0.9)
    add_child(node)
    return node

func _material(color: Color, rough: float) -> StandardMaterial3D:
    var mat := StandardMaterial3D.new()
    mat.albedo_color = color
    mat.roughness = rough
    return mat

func _make_ui() -> void:
    var layer := CanvasLayer.new()
    add_child(layer)
    var panel := VBoxContainer.new()
    panel.anchor_left = 0.02
    panel.anchor_top = 0.03
    panel.anchor_right = 0.98
    panel.anchor_bottom = 0.97
    layer.add_child(panel)
    status_label = Label.new()
    status_label.text = "استقامت | موتور سه‌بعدی Godot"
    status_label.add_theme_color_override("font_color", Color.WHITE)
    panel.add_child(status_label)
    var row := HBoxContainer.new()
    panel.add_child(row)
    _button(row, "پرتاب", _launch)
    _button(row, "جداسازی ناوچه‌ها", _toggle_scouts)
    _button(row, "چرخش چپ", func(): yaw -= 0.12; _steer())
    _button(row, "چرخش راست", func(): yaw += 0.12; _steer())
    var row2 := HBoxContainer.new()
    panel.add_child(row2)
    _button(row2, "رانش", func(): velocity.z -= 0.7)
    _button(row2, "ترمز", func(): velocity = velocity.move_toward(Vector3.ZERO, 1.0))
    _button(row2, "بالا", func(): velocity.y += 0.45)
    _button(row2, "پایین", func(): velocity.y -= 0.45)
    _button(row2, "نمای زمین", func(): camera.look_at(earth.position, Vector3.UP))

func _button(parent: Container, title: String, action: Callable) -> void:
    var b := Button.new()
    b.text = title
    b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
    b.custom_minimum_size.y = 42
    b.pressed.connect(action)
    parent.add_child(b)

func _launch() -> void:
    launching = true
    launch_time = 0.0
    ship.position = Vector3.ZERO
    velocity = Vector3.ZERO
    status_label.text = "پرتاب آغاز شد؛ صعود از سطح زمین"

func _toggle_scouts() -> void:
    detached = not detached
    status_label.text = "ناوچه‌ها جدا شدند" if detached else "ناوچه‌ها متصل شدند"

func _steer() -> void:
    ship.rotation.y = yaw
    camera.position = ship.position + Vector3(sin(yaw) * 10.0, 3.0 + pitch * 4.0, cos(yaw) * 10.0)
    camera.look_at(ship.position, Vector3.UP)

func _load_earth_texture() -> void:
    earth_http = HTTPRequest.new()
    add_child(earth_http)
    earth_http.request_completed.connect(_on_earth_downloaded)
    var cache_path := "user://earth_nasa.jpg"
    if FileAccess.file_exists(cache_path):
        _apply_earth_texture(cache_path)
    else:
        earth_http.request("https://assets.science.nasa.gov/content/dam/science/esd/eo/images/bmng/bmng-base/january/world.200401.3x5400x2700.jpg")

func _on_earth_downloaded(_result: int, code: int, _headers: PackedStringArray, body: PackedByteArray) -> void:
    if code != 200 or body.is_empty():
        status_label.text = "بافت زمین دریافت نشد؛ برای بار اول اینترنت لازم است."
        return
    var file := FileAccess.open("user://earth_nasa.jpg", FileAccess.WRITE)
    if file:
        file.store_buffer(body)
        file.close()
        _apply_earth_texture("user://earth_nasa.jpg")

func _apply_earth_texture(path: String) -> void:
    var image := Image.load_from_file(path)
    if image == null or image.is_empty():
        return
    image.resize(2048, 1024, Image.INTERPOLATE_LANCZOS)
    var texture := ImageTexture.create_from_image(image)
    var mat := StandardMaterial3D.new()
    mat.albedo_texture = texture
    mat.roughness = 0.95
    earth.material_override = mat
    status_label.text = "بافت زمین ناسا بارگذاری شد"
