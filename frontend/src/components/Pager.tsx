import { Button } from "./FormControls";

export function Pager({
  page,
  totalPages,
  onPage,
}: {
  page: number;
  totalPages: number;
  onPage: (page: number) => void;
}) {
  if (totalPages <= 1) {
    return null;
  }
  return (
    <div className="pager">
      <Button
        type="button"
        className="secondary"
        disabled={page <= 0}
        onClick={() => onPage(page - 1)}
      >
        Précédent
      </Button>
      <span>
        {page + 1} / {totalPages}
      </span>
      <Button
        type="button"
        className="secondary"
        disabled={page + 1 >= totalPages}
        onClick={() => onPage(page + 1)}
      >
        Suivant
      </Button>
    </div>
  );
}
