Place movie poster images here for the 8 seeded films.

The backend seeder matches posters by FILM NAME (filename without extension).
Use the exact film name or a normalized form (e.g. colon replaced by space).
Examples:
  Dune Part Two.jpg, Dune Part Two.png     -> Dune: Part Two
  Venom The Last Dance.jpg                 -> Venom: The Last Dance
  Project Artemis.png                      -> Project Artemis
  The Fall Guy.jpg                         -> The Fall Guy
  Furiosa A Mad Max Saga.png               -> Furiosa: A Mad Max Saga
  Minecraft.png                            -> Minecraft
  Red One.png                              -> Red One
  Kinds of Kindness.png                    -> Kinds of Kindness
Supported formats: .png, .jpg, .jpeg

Existing films: If your database already has films but no showtimes or posters,
place images named by film (or 1.png–8.png) here and restart the backend with
app.seed.add-showtimes-for-existing-films=true (default). The seeder will add
3 weeks of showtimes for films that have none and attach posters for films
that have no poster images.
