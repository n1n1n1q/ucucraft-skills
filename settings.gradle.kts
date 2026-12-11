rootProject.name = "ucucraft-skills"

includeBuild("../ucucraft-items")

if (file("../ucucraft-countries").isDirectory) includeBuild("../ucucraft-countries")
