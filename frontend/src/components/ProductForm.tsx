import { useState, type FormEvent } from 'react';
import type { Product, ProductInput } from '../types';

interface Props {
  product: Product | null;
  disabled: boolean;
  errors: Record<string, string>;
  onSave: (input: ProductInput) => Promise<boolean>;
  onCancel: () => void;
}

export default function ProductForm({ product, disabled, errors, onSave, onCancel }: Props) {
  const [name, setName] = useState(product?.name || '');
  const [description, setDescription] = useState(product?.description || '');
  const [price, setPrice] = useState(product ? String(product.price) : '');

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const saved = await onSave({ name: name.trim(), description, price: Number(price) });
    if (saved) {
      setName('');
      setDescription('');
      setPrice('');
    }
  }

  return (
    <section>
      <h2>{product ? `Edit product #${product.id}` : 'Add product'}</h2>
      <form onSubmit={submit}>
        <fieldset disabled={disabled}>
          <label htmlFor="product-name">Name</label>
          <input id="product-name" required maxLength={120} value={name}
            onChange={(event) => setName(event.target.value)}
            aria-invalid={Boolean(errors.name)} aria-describedby="name-error" />
          <small id="name-error" className="error">{errors.name}</small>

          <label htmlFor="description">Description (optional)</label>
          <textarea id="description" rows={3} maxLength={2000} value={description}
            onChange={(event) => setDescription(event.target.value)}
            aria-invalid={Boolean(errors.description)} aria-describedby="description-error" />
          <small id="description-error" className="error">{errors.description}</small>

          <label htmlFor="price">Price</label>
          <input id="price" type="number" required min="0.01" max="9999999999.99" step="0.01"
            value={price} onChange={(event) => setPrice(event.target.value)}
            aria-invalid={Boolean(errors.price)} aria-describedby="price-error" />
          <small id="price-error" className="error">{errors.price}</small>

          <div className="actions">
            <button type="submit">{product ? 'Save changes' : 'Add product'}</button>
            {product && <button type="button" onClick={onCancel}>Cancel edit</button>}
          </div>
        </fieldset>
      </form>
    </section>
  );
}
