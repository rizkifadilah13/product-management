import { useEffect, useState, type FormEvent } from 'react';
import { ApiError, apiRequest } from '../api';
import type { Product, ProductFilters, ProductInput } from '../types';
import ProductForm from './ProductForm';

interface Props {
  token: string;
  onSessionExpired: () => void;
}

const emptyFilters: ProductFilters = { name: '', minPrice: '', maxPrice: '' };

export default function ProductsPage({ token, onSessionExpired }: Props) {
  const [products, setProducts] = useState<Product[]>([]);
  const [filters, setFilters] = useState(emptyFilters);
  const [appliedFilters, setAppliedFilters] = useState(emptyFilters);
  const [reload, setReload] = useState(0);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [listError, setListError] = useState('');
  const [notice, setNotice] = useState('');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [editing, setEditing] = useState<Product | null>(null);
  const [detail, setDetail] = useState<Product | null>(null);

  useEffect(() => {
    const controller = new AbortController();
    const query = new URLSearchParams();
    for (const [key, value] of Object.entries(appliedFilters)) {
      if (value.trim()) query.set(key, value.trim());
    }
    setLoading(true);
    setListError('');
    apiRequest<Product[]>(`/products?${query}`, { signal: controller.signal }, token)
      .then((result) => {
        if (!controller.signal.aborted) setProducts(result);
      })
      .catch((error) => {
        if (controller.signal.aborted) return;
        if (error instanceof ApiError && error.status === 401) {
          onSessionExpired();
        } else {
          setListError(error instanceof Error ? error.message : 'Could not load products.');
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    // Cancel the old request when filters change or the user logs out.
    return () => controller.abort();
  }, [token, appliedFilters, reload, onSessionExpired]);

  function showError(error: unknown) {
    if (error instanceof ApiError && error.status === 401) {
      onSessionExpired();
      return;
    }
    setError(error instanceof Error ? error.message : 'Something went wrong.');
  }

  function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError('');
    setNotice('');
    if (filters.minPrice && filters.maxPrice && Number(filters.minPrice) > Number(filters.maxPrice)) {
      setError('Minimum price must not be greater than maximum price.');
      return;
    }
    setAppliedFilters({ ...filters });
  }

  async function save(input: ProductInput): Promise<boolean> {
    setBusy(true);
    setError('');
    setNotice('');
    setFieldErrors({});
    try {
      await apiRequest<Product>(editing ? `/products/${editing.id}` : '/products', {
        method: editing ? 'PUT' : 'POST',
        body: JSON.stringify(input),
      }, token);
      setNotice(editing ? 'Product updated.' : 'Product added.');
      setEditing(null);
      setDetail(null);
      setReload((value) => value + 1);
      return true;
    } catch (error) {
      showError(error);
      if (error instanceof ApiError) setFieldErrors(error.errors);
      return false;
    } finally {
      setBusy(false);
    }
  }

  async function openProduct(id: number, edit: boolean) {
    setBusy(true);
    setError('');
    setNotice('');
    setFieldErrors({});
    try {
      const product = await apiRequest<Product>(`/products/${id}`, {}, token);
      if (edit) {
        setEditing(product);
        setDetail(null);
      } else {
        setDetail(product);
      }
    } catch (error) {
      showError(error);
    } finally {
      setBusy(false);
    }
  }

  async function remove(product: Product) {
    if (!window.confirm(`Delete "${product.name}"?`)) return;
    setBusy(true);
    setError('');
    setNotice('');
    try {
      await apiRequest<void>(`/products/${product.id}`, { method: 'DELETE' }, token);
      if (editing?.id === product.id) setEditing(null);
      if (detail?.id === product.id) setDetail(null);
      setFieldErrors({});
      setNotice('Product deleted.');
      setReload((value) => value + 1);
    } catch (error) {
      showError(error);
    } finally {
      setBusy(false);
    }
  }

  const disabled = loading || busy;

  return (
    <>
      {error && <p role="alert" className="error">{error}</p>}
      {notice && <p role="status">{notice}</p>}
      {busy && <p role="status">Please wait...</p>}

      <section>
        <h2>Products</h2>
        <form onSubmit={search}>
          <fieldset className="filters" disabled={disabled}>
            <div>
              <label htmlFor="search-name">Search by name</label>
              <input id="search-name" value={filters.name}
                onChange={(event) => setFilters({ ...filters, name: event.target.value })} />
            </div>
            <div>
              <label htmlFor="min-price">Minimum price</label>
              <input id="min-price" type="number" min="0" step="0.01" value={filters.minPrice}
                onChange={(event) => setFilters({ ...filters, minPrice: event.target.value })} />
            </div>
            <div>
              <label htmlFor="max-price">Maximum price</label>
              <input id="max-price" type="number" min="0" step="0.01" value={filters.maxPrice}
                onChange={(event) => setFilters({ ...filters, maxPrice: event.target.value })} />
            </div>
            <div className="actions">
              <button type="submit">Search</button>
              <button type="button" onClick={() => {
                setFilters(emptyFilters);
                setAppliedFilters({ ...emptyFilters });
                setError('');
                setNotice('');
              }}>Reset</button>
              <button type="button" onClick={() => setReload((value) => value + 1)}>Refresh</button>
            </div>
          </fieldset>
        </form>

        {loading ? <p role="status">Loading products...</p> : listError ? (
          <p role="alert" className="error">{listError} Use Refresh to try again.</p>
        ) : products.length === 0 ? <p>No products found.</p> : (
          <div className="table-wrapper">
            <table>
              <thead><tr><th>ID</th><th>Name</th><th>Price</th><th>Actions</th></tr></thead>
              <tbody>
                {products.map((product) => (
                  <tr key={product.id}>
                    <td>{product.id}</td>
                    <td>{product.name}</td>
                    <td>{product.price.toFixed(2)}</td>
                    <td className="actions">
                      <button type="button" disabled={disabled} onClick={() => openProduct(product.id, false)}>View</button>
                      <button type="button" disabled={disabled} onClick={() => openProduct(product.id, true)}>Edit</button>
                      <button type="button" disabled={disabled} onClick={() => remove(product)}>Delete</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {detail && (
        <section>
          <h2>Product details</h2>
          <dl>
            <dt>ID</dt><dd>{detail.id}</dd>
            <dt>Name</dt><dd>{detail.name}</dd>
            <dt>Description</dt><dd className="description">{detail.description || '-'}</dd>
            <dt>Price</dt><dd>{detail.price.toFixed(2)}</dd>
            <dt>Created at</dt><dd>{new Date(detail.createdAt).toLocaleString()}</dd>
          </dl>
          <button type="button" onClick={() => setDetail(null)}>Close details</button>
        </section>
      )}

      <ProductForm key={editing?.id ?? 'new'} product={editing} disabled={disabled}
        errors={fieldErrors} onSave={save} onCancel={() => {
          setEditing(null);
          setFieldErrors({});
          setError('');
        }} />
    </>
  );
}
