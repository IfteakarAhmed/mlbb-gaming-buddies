import { Link } from 'react-router'

export function NotFoundPage() {
  return (
    <section>
      <h1 className="text-2xl font-semibold">Page not found</h1>
      <p className="mt-2 text-muted-foreground">
        That page doesn't exist. <Link className="underline" to="/">Back to home</Link>
      </p>
    </section>
  )
}
