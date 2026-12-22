// The following is Odin code (odin-lang). Odin declares procedures with `name :: proc`.
package example

import "core:fmt"

Vec2 :: [2]f32

Enemy :: struct {
	health: i32,
	pos:    Vec2,
}

// Sum of all health
TotalHealth :: proc(enemies: []Enemy) -> (total: i32) {
	for e in enemies do total += e.health
	return
}

main :: proc() {
	for i in 0 ..< 3 {
		fmt.println(i)
	}
}

