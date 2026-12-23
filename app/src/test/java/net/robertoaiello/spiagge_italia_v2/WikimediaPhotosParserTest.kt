package net.robertoaiello.spiagge_italia_v2

import net.robertoaiello.spiagge_italia_v2.data.remote.WikimediaPhotosClient
import org.junit.Assert.assertEquals
import org.junit.Test

class WikimediaPhotosParserTest {

    @Test
    fun `keeps sea and historic center photos while rejecting people, animals, flora, and maps`() {
        val json = """
            {
              "query": {
                "pages": {
                  "100": {
                    "title": "File:Scala_dei_Turchi_beach_panorama.jpg",
                    "imageinfo": [
                      {
                        "thumburl": "https://upload.wikimedia.org/scala_1080.jpg",
                        "mime": "image/jpeg",
                        "width": 1080,
                        "height": 720,
                        "extmetadata": {
                          "Categories": { "value": "Beaches of Sicily|Scala dei Turchi" },
                          "Artist": { "value": "<a href=\"https://example.org\">Mario Rossi</a>" },
                          "LicenseShortName": { "value": "CC BY-SA 4.0" }
                        }
                      }
                    ]
                  },
                  "101": {
                    "title": "File:Taormina_centro_storico.jpg",
                    "imageinfo": [
                      {
                        "thumburl": "https://upload.wikimedia.org/centro_1080.jpg",
                        "mime": "image/jpeg",
                        "width": 1080,
                        "height": 720,
                        "extmetadata": {
                          "Categories": { "value": "Historic centers in Sicily" }
                        }
                      }
                    ]
                  },
                  "102": {
                    "title": "File:Andrea_Camilleri_Premio_Chiara.jpg",
                    "imageinfo": [
                      {
                        "thumburl": "https://upload.wikimedia.org/person.jpg",
                        "mime": "image/jpeg",
                        "width": 800,
                        "height": 1000,
                        "extmetadata": {
                          "Categories": { "value": "Italian writers|Portraits" }
                        }
                      }
                    ]
                  },
                  "103": {
                    "title": "File:Acquariotremiti_pesci.jpg",
                    "imageinfo": [
                      {
                        "thumburl": "https://upload.wikimedia.org/aquarium.jpg",
                        "mime": "image/jpeg",
                        "width": 1000,
                        "height": 750,
                        "extmetadata": {
                          "Categories": { "value": "Aquariums in Italy" }
                        }
                      }
                    ]
                  },
                  "104": {
                    "title": "File:Ampelodesmos_mauritanicus_Zingaro.jpg",
                    "imageinfo": [
                      {
                        "thumburl": "https://upload.wikimedia.org/flora.jpg",
                        "mime": "image/jpeg",
                        "width": 1000,
                        "height": 750,
                        "extmetadata": {
                          "Categories": { "value": "Flora of Sicily" }
                        }
                      }
                    ]
                  },
                  "105": {
                    "title": "File:Sicily_location_map.jpg",
                    "imageinfo": [
                      {
                        "thumburl": "https://upload.wikimedia.org/map.jpg",
                        "mime": "image/jpeg",
                        "width": 1000,
                        "height": 900
                      }
                    ]
                  }
                }
              }
            }
        """.trimIndent()

        val photos = WikimediaPhotosClient.parseWikimediaPages(json)
        assertEquals(2, photos.size)
        // Sea/beach photo must rank first ahead of historic center
        assertEquals("https://upload.wikimedia.org/scala_1080.jpg", photos[0].fullUrl)
        assertEquals("https://upload.wikimedia.org/centro_1080.jpg", photos[1].fullUrl)
        assertEquals("Mario Rossi", photos[0].author)
        assertEquals("CC BY-SA 4.0", photos[0].license)
    }

    @Test
    fun `returns empty list when Wikimedia reports cirrussearch error`() {
        val json = """
            {
              "error": {
                "code": "cirrussearch-too-busy-error",
                "info": "Search is currently too busy."
              }
            }
        """.trimIndent()

        val photos = WikimediaPhotosClient.parseWikimediaPages(json)
        assertEquals(0, photos.size)
    }

    @Test
    fun `openverse parser enforces copyright-free licenses and beach relevance`() {
        val json = """
            {
              "results": [
                {
                  "title": "Spiaggia di Alba Adriatica panorama",
                  "url": "https://upload.wikimedia.org/alba.jpg",
                  "thumbnail": "https://api.openverse.org/v1/thumbs/alba.jpg",
                  "license": "by-sa",
                  "creator": "Luca Bianchi",
                  "width": 1600,
                  "height": 900,
                  "tags": [{"name": "beach"}, {"name": "sea"}]
                },
                {
                  "title": "Alba Adriatica non commercial beach",
                  "url": "https://example.org/nc.jpg",
                  "license": "by-nc",
                  "width": 1200,
                  "height": 800,
                  "tags": [{"name": "beach"}]
                },
                {
                  "title": "Alba Adriatica dog on beach",
                  "url": "https://example.org/dog.jpg",
                  "license": "cc0",
                  "width": 1200,
                  "height": 800,
                  "tags": [{"name": "dog"}, {"name": "beach"}]
                }
              ]
            }
        """.trimIndent()

        val scored = WikimediaPhotosClient.parseOpenverseResults(json, "Alba Adriatica")
        assertEquals(1, scored.size)
        assertEquals("https://upload.wikimedia.org/alba.jpg", scored[0].photo.fullUrl)
        assertEquals("CC BY-SA", scored[0].photo.license)
        assertEquals("Luca Bianchi", scored[0].photo.author)
    }
}
