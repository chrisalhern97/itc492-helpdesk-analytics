.PHONY: paper
paper:
	latexmk -cd -pdf -interaction=nonstopmode -halt-on-error paper/main.tex
